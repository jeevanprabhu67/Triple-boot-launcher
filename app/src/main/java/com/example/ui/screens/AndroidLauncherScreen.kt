package com.example.ui.screens

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DetectedLinuxApp
import com.example.data.DeviceTelemetry
import com.example.data.InstalledAppInfo
import com.example.ui.LauncherFilter
import com.example.ui.components.LinuxQuickLaunchMenu
import com.example.ui.theme.AmberTelemetry
import com.example.ui.theme.CyanLinux
import com.example.ui.theme.CyanLinuxContainer
import com.example.ui.theme.EmeraldAndroid
import com.example.ui.theme.EmeraldAndroidContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun AndroidLauncherScreen(
  telemetry: DeviceTelemetry,
  installedApps: List<InstalledAppInfo>,
  pinnedPackages: Set<String>,
  appsLoading: Boolean,
  detectedLinuxApps: List<DetectedLinuxApp>,
  activeVncPorts: List<Int>,
  isVncConnected: Boolean,
  onPickDefaultDock: (List<InstalledAppInfo>) -> List<InstalledAppInfo>,
  onFilterApps: (List<InstalledAppInfo>, String, LauncherFilter) -> List<InstalledAppInfo>,
  onLaunchApp: (String, String) -> Unit,
  onTogglePinApp: (String) -> Unit,
  onOpenAppInfo: (String) -> Unit,
  onOpenSystemSettings: (String) -> Unit,
  onRefreshApps: () -> Unit,
  onRescanLinuxApps: () -> Unit,
  onQuickLaunchLinuxApp: (DetectedLinuxApp) -> Unit,
  onSwitchToDex: () -> Unit,
  onSwitchToDualBoot: () -> Unit,
  onSwitchToLinuxVnc: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var activeFilter by remember { mutableStateOf(LauncherFilter.ALL) }
  var selectedAppForOptions by remember { mutableStateOf<InstalledAppInfo?>(null) }
  var showQuickControls by remember { mutableStateOf(false) }
  var currentTime by remember { mutableStateOf("") }
  var currentDate by remember { mutableStateOf("") }

  LaunchedEffect(Unit) {
    val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    while (true) {
      val now = Date()
      currentTime = timeFmt.format(now)
      currentDate = dateFmt.format(now)
      delay(15_000L)
    }
  }

  BackHandler {
    if (searchQuery.isNotEmpty()) {
      searchQuery = ""
    } else {
      onSwitchToDualBoot()
    }
  }

  val filteredApps =
    remember(installedApps, searchQuery, activeFilter) {
      onFilterApps(installedApps, searchQuery, activeFilter)
    }

  val userAppsCount = remember(installedApps) { installedApps.count { !it.isSystemApp } }

  val hasCustomPins = pinnedPackages.isNotEmpty()
  val dockApps =
    remember(installedApps, pinnedPackages) {
      if (pinnedPackages.isNotEmpty()) {
        installedApps.filter { pinnedPackages.contains(it.packageName) }
      } else {
        onPickDefaultDock(installedApps)
      }
    }

  Box(modifier = Modifier.fillMaxSize()) {
    Image(
      painter = painterResource(id = R.drawable.img_launcher_wallpaper),
      contentDescription = null,
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop,
    )
    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.70f)))

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
      Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Spacer(modifier = Modifier.height(2.dp))

        // Android 17 Expressive At-a-Glance Header + Switcher
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Row(
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = currentTime.ifEmpty { "00:00" },
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
              )
              Text(
                text = currentDate,
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldAndroid,
                modifier = Modifier.padding(bottom = 3.dp),
              )
            }
            Text(
              text =
                "Android 17 UI · GPU Accel · RAM ${telemetry.availableRamMb} MB free · ${telemetry.batteryPercent}%",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = SlateElevated.copy(alpha = 0.92f),
              border = BorderStroke(1.dp, EmeraldAndroid.copy(alpha = 0.45f)),
              onClick = onSwitchToDex,
              modifier = Modifier.testTag("launcher_to_dex_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  Icons.Filled.DesktopWindows,
                  contentDescription = "DeX Desktop Mode",
                  tint = EmeraldAndroid,
                  modifier = Modifier.size(16.dp),
                )
                Text("DeX", style = MaterialTheme.typography.labelLarge, color = EmeraldAndroid)
              }
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = CyanLinuxContainer.copy(alpha = 0.92f),
              border = BorderStroke(1.dp, CyanLinux.copy(alpha = 0.45f)),
              onClick = onSwitchToLinuxVnc,
              modifier = Modifier.testTag("launcher_to_linux_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  Icons.Filled.Terminal,
                  contentDescription = "Switch to Linux VNC",
                  tint = CyanLinux,
                  modifier = Modifier.size(16.dp),
                )
                Text("Linux", style = MaterialTheme.typography.labelLarge, color = CyanLinux)
              }
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = SlateElevated.copy(alpha = 0.92f),
              border = BorderStroke(1.dp, SlateBorder),
              onClick = onSwitchToDualBoot,
              modifier = Modifier.testTag("launcher_to_boot_menu_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  Icons.Filled.PowerSettingsNew,
                  contentDescription = "Dual-Boot Menu",
                  tint = AmberTelemetry,
                  modifier = Modifier.size(16.dp),
                )
                Text("Boot", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
              }
            }
          }
        }

        // Android 17 Quick Controls Strip (Collapsible)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = SlateSurface.copy(alpha = 0.86f),
          border = BorderStroke(1.dp, SlateBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { showQuickControls = !showQuickControls }
                  .testTag("toggle_quick_controls"),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "QUICK CONTROLS & DEVICE SETTINGS",
                style = MaterialTheme.typography.labelSmall,
                color = CyanLinux,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = onRefreshApps,
                  modifier = Modifier.size(28.dp).testTag("refresh_apps_button"),
                ) {
                  Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "Refresh existing apps",
                    tint = EmeraldAndroid,
                    modifier = Modifier.size(16.dp),
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                  imageVector =
                    if (showQuickControls) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                  contentDescription = "Toggle Quick Controls",
                  tint = TextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            AnimatedVisibility(visible = showQuickControls) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                QuickControlPill(
                  icon = Icons.Filled.Wifi,
                  label = "Wi-Fi",
                  modifier = Modifier.weight(1f),
                  onClick = { onOpenSystemSettings(Settings.ACTION_WIFI_SETTINGS) },
                )
                QuickControlPill(
                  icon = Icons.Filled.Bluetooth,
                  label = "BT",
                  modifier = Modifier.weight(1f),
                  onClick = { onOpenSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS) },
                )
                QuickControlPill(
                  icon = Icons.Filled.BrightnessMedium,
                  label = "Display",
                  modifier = Modifier.weight(1f),
                  onClick = { onOpenSystemSettings(Settings.ACTION_DISPLAY_SETTINGS) },
                )
                QuickControlPill(
                  icon = Icons.Filled.Settings,
                  label = "Settings",
                  modifier = Modifier.weight(1f),
                  onClick = { onOpenSystemSettings(Settings.ACTION_SETTINGS) },
                )
              }
            }
          }
        }

        // Linux Quick Launch Menu (Detects Linux Apps & 1-Tap VNC Launch)
        LinuxQuickLaunchMenu(
          detectedApps = detectedLinuxApps,
          activeVncPorts = activeVncPorts,
          isVncConnected = isVncConnected,
          onRescan = onRescanLinuxApps,
          onLaunchApp = onQuickLaunchLinuxApp,
        )

        // Smart Existing Apps Quick Dock
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = SlateSurface.copy(alpha = 0.88f),
          border = BorderStroke(1.dp, EmeraldAndroid.copy(alpha = 0.28f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (hasCustomPins) "PINNED DOCK" else "QUICK DOCK (EXISTING APPS)",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldAndroid,
              )
              Text(
                text = "Hold app to pin/unpin",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
            }

            if (dockApps.isEmpty()) {
              Text(
                text = "Scanning your installed apps…",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 4.dp),
              )
            } else {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(
                  items = dockApps,
                  key = { "${it.packageName}/${it.activityName}" },
                  contentType = { "dock_app" },
                ) { app ->
                  AppIconTile(
                    app = app,
                    isPinned = pinnedPackages.contains(app.packageName),
                    onClick = { onLaunchApp(app.packageName, app.activityName) },
                    onLongClick = { selectedAppForOptions = app },
                  )
                }
              }
            }
          }
        }

        // Search Bar
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = {
            Text(stringResource(R.string.launcher_search_hint), color = TextMuted)
          },
          leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldAndroid)
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = TextSecondary)
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = SlateSurface.copy(alpha = 0.92f),
              unfocusedContainerColor = SlateSurface.copy(alpha = 0.86f),
              focusedBorderColor = EmeraldAndroid,
              unfocusedBorderColor = SlateBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
          modifier = Modifier.fillMaxWidth().testTag("launcher_search_input"),
        )

        // Category Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val filters =
            listOf(
              LauncherFilter.ALL to "All Apps (${installedApps.size})",
              LauncherFilter.USER_APPS to "My Apps ($userAppsCount)",
              LauncherFilter.BROWSERS_TOOLS to "Browsers & Tools",
              LauncherFilter.COMMUNICATION to "Comms",
              LauncherFilter.SYSTEM to "System",
            )
          items(filters) { (filter, label) ->
            FilterChip(
              selected = activeFilter == filter,
              onClick = { activeFilter = filter },
              label = { Text(label, style = MaterialTheme.typography.labelLarge) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = EmeraldAndroidContainer,
                  selectedLabelColor = EmeraldAndroid,
                  containerColor = SlateSurface.copy(alpha = 0.85f),
                  labelColor = TextSecondary,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = activeFilter == filter,
                  borderColor = SlateBorder,
                  selectedBorderColor = EmeraldAndroid,
                ),
            )
          }
        }

        // App Drawer Grid
        if (appsLoading) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = EmeraldAndroid)
          }
        } else if (filteredApps.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Filled.Apps,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(40.dp),
              )
              Text("No matching apps found", color = TextSecondary)
            }
          }
        } else {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 82.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().testTag("launcher_app_grid"),
          ) {
            items(
              items = filteredApps,
              key = { "${it.packageName}/${it.activityName}" },
              contentType = { "drawer_app" },
            ) { app ->
              AppIconTile(
                app = app,
                isPinned = pinnedPackages.contains(app.packageName),
                onClick = { onLaunchApp(app.packageName, app.activityName) },
                onLongClick = { selectedAppForOptions = app },
              )
            }
          }
        }
      }
    }
  }

  selectedAppForOptions?.let { app ->
    val isPinned = pinnedPackages.contains(app.packageName)
    AlertDialog(
      onDismissRequest = { selectedAppForOptions = null },
      containerColor = SlateSurface,
      title = { Text(app.label, color = TextPrimary) },
      text = {
        Text(
          text = app.packageName,
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onTogglePinApp(app.packageName)
            selectedAppForOptions = null
          }
        ) {
          Icon(
            Icons.Filled.PushPin,
            contentDescription = null,
            tint = EmeraldAndroid,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isPinned) "Unpin from Dock" else "Pin to Dock", color = EmeraldAndroid)
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            onOpenAppInfo(app.packageName)
            selectedAppForOptions = null
          }
        ) {
          Icon(
            Icons.Filled.Info,
            contentDescription = null,
            tint = CyanLinux,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("App Info", color = CyanLinux)
        }
      },
    )
  }
}

@Composable
private fun QuickControlPill(
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SlateElevated,
    border = BorderStroke(1.dp, SlateBorder),
    onClick = onClick,
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
      Icon(icon, contentDescription = label, tint = CyanLinux, modifier = Modifier.size(18.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppIconTile(
  app: InstalledAppInfo,
  isPinned: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier =
      Modifier.width(78.dp)
        .clip(RoundedCornerShape(16.dp))
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .padding(vertical = 6.dp, horizontal = 4.dp)
        .testTag("app_tile_${app.packageName}"),
  ) {
    Box(contentAlignment = Alignment.TopEnd) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateElevated.copy(alpha = 0.92f),
        border =
          BorderStroke(
            1.dp,
            if (isPinned) EmeraldAndroid.copy(alpha = 0.55f) else SlateBorder,
          ),
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          if (app.iconImageBitmap != null) {
            Image(
              bitmap = app.iconImageBitmap,
              contentDescription = app.label,
              modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
              contentScale = ContentScale.Fit,
            )
          } else {
            Icon(
              imageVector = Icons.Filled.Apps,
              contentDescription = app.label,
              tint = TextSecondary,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }
      if (isPinned) {
        Box(
          modifier =
            Modifier.size(12.dp).clip(CircleShape).background(EmeraldAndroid)
        )
      }
    }
    Text(
      text = app.label,
      style = MaterialTheme.typography.bodyMedium,
      color = TextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
  }
}
