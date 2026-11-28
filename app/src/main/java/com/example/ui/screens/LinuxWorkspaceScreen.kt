package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BootPreferences
import com.example.data.DeviceTelemetry
import com.example.data.VncProfile
import com.example.linux.LinuxDistroGuide
import com.example.linux.LinuxInstallOptions
import com.example.ui.components.OnScreenDesktopKeyboard
import com.example.ui.theme.AmberTelemetry
import com.example.ui.theme.CyanLinux
import com.example.ui.theme.CyanLinuxContainer
import com.example.ui.theme.EmeraldAndroid
import com.example.ui.theme.EmeraldAndroidContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoseError
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.vnc.VncClient
import com.example.vnc.VncConnectionState
import com.example.vnc.VncFrameState
import kotlin.math.roundToInt

enum class LinuxTab {
  VNC_VIEWER,
  DISTRO_INSTALLER,
  BOOTLOADER_ARCH,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinuxWorkspaceScreen(
  initialTab: LinuxTab = LinuxTab.VNC_VIEWER,
  telemetry: DeviceTelemetry,
  preferences: BootPreferences,
  installOptions: LinuxInstallOptions,
  watchingForVnc: Boolean,
  activeVncPorts: List<Int>,
  vncConnectionState: VncConnectionState,
  vncFrameState: VncFrameState,
  vncClient: VncClient,
  shellOutput: String,
  onScanPorts: () -> Unit,
  onSelectProfile: (String) -> Unit,
  onSaveProfile: (VncProfile) -> Unit,
  onDeleteProfile: (String) -> Unit,
  onConnectVnc: (VncProfile) -> Unit,
  onDisconnectVnc: () -> Unit,
  onUpdateInstallOptions: ((LinuxInstallOptions) -> LinuxInstallOptions) -> Unit,
  onStartLinuxInstall: () -> Unit,
  onToggleWatchForVnc: () -> Unit,
  onLaunchLinuxAppInVnc: (String) -> Unit,
  onCopyText: (String, String) -> Unit,
  onOpenTermux: () -> Unit,
  onOpenSafeBrowser: (String) -> Unit,
  onRunShellCommand: (String) -> Unit,
  onBackToBootSelector: () -> Unit,
) {
  var currentTab by remember { mutableStateOf(initialTab) }
  var showAddProfileDialog by remember { mutableStateOf(false) }

  BackHandler {
    if (vncConnectionState is VncConnectionState.Connected) {
      onDisconnectVnc()
    } else {
      onBackToBootSelector()
    }
  }

  val isVncFullscreen =
    currentTab == LinuxTab.VNC_VIEWER && vncConnectionState is VncConnectionState.Connected

  Scaffold(
    containerColor = ObsidianBg,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      if (!isVncFullscreen) {
        TopAppBar(
          title = {
            Column {
              Text(
                "Linux & VNC Workspace",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
              )
              Text(
                text = "Real Linux · Blender, GIMP, LibreOffice & Chromium",
                style = MaterialTheme.typography.labelSmall,
                color = CyanLinux,
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBackToBootSelector,
              modifier = Modifier.testTag("linux_back_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to Boot Selector",
                tint = TextPrimary,
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateSurface),
        )
      }
    },
    bottomBar = {
      if (!isVncFullscreen) {
        NavigationBar(
          containerColor = SlateSurface,
          contentColor = TextPrimary,
          modifier = Modifier.navigationBarsPadding(),
        ) {
          NavigationBarItem(
            selected = currentTab == LinuxTab.VNC_VIEWER,
            onClick = { currentTab = LinuxTab.VNC_VIEWER },
            icon = { Icon(Icons.Filled.DesktopWindows, contentDescription = null) },
            label = { Text("VNC Viewer") },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = CyanLinux,
                selectedTextColor = CyanLinux,
                indicatorColor = CyanLinuxContainer,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
              ),
          )
          NavigationBarItem(
            selected = currentTab == LinuxTab.DISTRO_INSTALLER,
            onClick = { currentTab = LinuxTab.DISTRO_INSTALLER },
            icon = { Icon(Icons.Filled.Download, contentDescription = null) },
            label = { Text("Install Linux") },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = CyanLinux,
                selectedTextColor = CyanLinux,
                indicatorColor = CyanLinuxContainer,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
              ),
          )
          NavigationBarItem(
            selected = currentTab == LinuxTab.BOOTLOADER_ARCH,
            onClick = { currentTab = LinuxTab.BOOTLOADER_ARCH },
            icon = { Icon(Icons.Filled.DeveloperBoard, contentDescription = null) },
            label = { Text("Boot Arch") },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = CyanLinux,
                selectedTextColor = CyanLinux,
                indicatorColor = CyanLinuxContainer,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
              ),
          )
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      when (currentTab) {
        LinuxTab.VNC_VIEWER ->
          VncViewerTabContent(
            preferences = preferences,
            activeVncPorts = activeVncPorts,
            watchingForVnc = watchingForVnc,
            connectionState = vncConnectionState,
            frameState = vncFrameState,
            vncClient = vncClient,
            onScanPorts = onScanPorts,
            onSelectProfile = onSelectProfile,
            onConnectVnc = onConnectVnc,
            onDisconnectVnc = onDisconnectVnc,
            onDeleteProfile = onDeleteProfile,
            onOpenAddProfile = { showAddProfileDialog = true },
            onJumpToDistroSetup = { currentTab = LinuxTab.DISTRO_INSTALLER },
            onToggleWatchForVnc = onToggleWatchForVnc,
            onLaunchLinuxAppInVnc = onLaunchLinuxAppInVnc,
            onOpenSafeBrowser = onOpenSafeBrowser,
          )
        LinuxTab.DISTRO_INSTALLER ->
          DistroAndInstallerTabContent(
            telemetry = telemetry,
            installOptions = installOptions,
            watchingForVnc = watchingForVnc,
            shellOutput = shellOutput,
            onUpdateInstallOptions = onUpdateInstallOptions,
            onStartLinuxInstall = onStartLinuxInstall,
            onToggleWatchForVnc = onToggleWatchForVnc,
            onCopyText = onCopyText,
            onOpenTermux = onOpenTermux,
            onOpenSafeBrowser = onOpenSafeBrowser,
            onRunShellCommand = onRunShellCommand,
          )
        LinuxTab.BOOTLOADER_ARCH -> BootloaderArchitectureTabContent()
      }
    }
  }

  if (showAddProfileDialog) {
    AddVncProfileDialog(
      onDismiss = { showAddProfileDialog = false },
      onSave = { profile ->
        onSaveProfile(profile)
        showAddProfileDialog = false
      },
    )
  }
}

@Composable
private fun VncViewerTabContent(
  preferences: BootPreferences,
  activeVncPorts: List<Int>,
  watchingForVnc: Boolean,
  connectionState: VncConnectionState,
  frameState: VncFrameState,
  vncClient: VncClient,
  onScanPorts: () -> Unit,
  onSelectProfile: (String) -> Unit,
  onConnectVnc: (VncProfile) -> Unit,
  onDisconnectVnc: () -> Unit,
  onDeleteProfile: (String) -> Unit,
  onOpenAddProfile: () -> Unit,
  onJumpToDistroSetup: () -> Unit,
  onToggleWatchForVnc: () -> Unit,
  onLaunchLinuxAppInVnc: (String) -> Unit,
  onOpenSafeBrowser: (String) -> Unit,
) {
  if (connectionState is VncConnectionState.Connected) {
    LiveVncCanvasSurface(
      connectionState = connectionState,
      frameState = frameState,
      vncClient = vncClient,
      onDisconnect = onDisconnectVnc,
      onLaunchLinuxAppInVnc = onLaunchLinuxAppInVnc,
      onOpenSafeBrowser = onOpenSafeBrowser,
    )
    return
  }

  val selectedProfile =
    preferences.vncProfiles.find { it.id == preferences.selectedVncProfileId }
      ?: preferences.vncProfiles.first()

  Column(
    modifier =
      Modifier.fillMaxSize()
        .widthIn(max = 640.dp)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Localhost VNC Port Probe + Auto-Install Callout
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = if (activeVncPorts.isNotEmpty()) EmeraldAndroidContainer else SlateElevated,
      border =
        BorderStroke(
          1.dp,
          if (activeVncPorts.isNotEmpty()) EmeraldAndroid.copy(alpha = 0.5f) else SlateBorder,
        ),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (activeVncPorts.isNotEmpty()) {
                  "Local VNC Live: ${activeVncPorts.joinToString { "127.0.0.1:$it" }}"
                } else if (watchingForVnc) {
                  "Waiting for Linux VNC (:5900–5905)…"
                } else {
                  "Linux VNC not started yet"
                },
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text =
                if (activeVncPorts.isNotEmpty()) {
                  "Tap Connect below to open your real Linux desktop."
                } else {
                  "First time? Install Real Linux (Blender, GIMP, LibreOffice, Chromium) in 1 tap."
                },
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
          IconButton(onClick = onScanPorts, modifier = Modifier.testTag("scan_vnc_ports_button")) {
            Icon(Icons.Filled.Refresh, contentDescription = "Scan Local VNC Ports", tint = CyanLinux)
          }
        }

        if (activeVncPorts.isEmpty()) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onJumpToDistroSetup,
              colors = ButtonDefaults.buttonColors(containerColor = EmeraldAndroid, contentColor = ObsidianBg),
              modifier = Modifier.weight(1f).testTag("install_linux_cta_button"),
            ) {
              Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Install Real Linux", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
              onClick = onToggleWatchForVnc,
              border = BorderStroke(1.dp, if (watchingForVnc) AmberTelemetry else CyanLinux),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                if (watchingForVnc) "Stop Auto-Wait" else "Auto-Connect",
                color = if (watchingForVnc) AmberTelemetry else CyanLinux,
              )
            }
          }
        }
      }
    }

    if (connectionState is VncConnectionState.Connecting) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyanLinuxContainer),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CircularProgressIndicator(
            color = CyanLinux,
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.5.dp,
          )
          Text(
            text = "Negotiating RFB 3.8 handshake with ${connectionState.target}…",
            color = TextPrimary,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onDisconnectVnc) { Text("Cancel", color = AmberTelemetry) }
        }
      }
    } else if (connectionState is VncConnectionState.Error) {
      Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RoseError.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "VNC Connection Failed (${connectionState.host}:${connectionState.port})",
            style = MaterialTheme.typography.titleMedium,
            color = RoseError,
          )
          Text(
            text = connectionState.message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          if (connectionState.host == "127.0.0.1" || connectionState.host == "localhost") {
            TextButton(onClick = onJumpToDistroSetup) {
              Text("Open Real Linux & Suite Installer ->", color = CyanLinux)
            }
          }
        }
      }
    }

    // Profiles Header + Add Button
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "VNC TARGET PROFILES",
        style = MaterialTheme.typography.labelLarge,
        color = CyanLinux,
      )
      TextButton(
        onClick = onOpenAddProfile,
        modifier = Modifier.testTag("add_vnc_profile_button"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = CyanLinux, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("New Host", color = CyanLinux)
      }
    }

    preferences.vncProfiles.forEach { profile ->
      val isSelected = profile.id == selectedProfile.id
      Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, if (isSelected) CyanLinux else SlateBorder),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        modifier =
          Modifier.fillMaxWidth()
            .clickable { onSelectProfile(profile.id) }
            .testTag("vnc_profile_${profile.id}"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(profile.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              if (profile.lowRam16Bit) {
                Surface(color = CyanLinuxContainer, shape = RoundedCornerShape(6.dp)) {
                  Text(
                    "RGB565",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanLinux,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }
            Text(
              text = "${profile.host}:${profile.port} · ${profile.distroTag}",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
          if (profile.id != "alpine_local") {
            IconButton(onClick = { onDeleteProfile(profile.id) }) {
              Icon(Icons.Filled.Delete, contentDescription = "Delete profile", tint = TextMuted)
            }
          }
        }
      }
    }

    Button(
      onClick = { onConnectVnc(selectedProfile) },
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("vnc_connect_button"),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = CyanLinux, contentColor = ObsidianBg),
    ) {
      Icon(Icons.Filled.PlayArrow, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        "Connect to ${selectedProfile.host}:${selectedProfile.port}",
        fontWeight = FontWeight.Bold,
      )
    }

    // Safe Login Chromium Bridge Card
    Card(
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, EmeraldAndroid.copy(alpha = 0.45f)),
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Filled.Security, contentDescription = null, tint = EmeraldAndroid)
          Text(
            stringResource(R.string.safe_chromium_title),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
        }
        Text(
          text =
            "For Google, banking, or sensitive logins, use Native Android Browser (full OS sandbox & Play Integrity) instead of PRoot Linux Chromium (--no-sandbox).",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        OutlinedButton(
          onClick = { onOpenSafeBrowser("https://accounts.google.com") },
          modifier = Modifier.fillMaxWidth().testTag("safe_browser_login_button"),
          border = BorderStroke(1.dp, EmeraldAndroid.copy(alpha = 0.6f)),
        ) {
          Icon(
            Icons.Filled.OpenInBrowser,
            contentDescription = null,
            tint = EmeraldAndroid,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Open Safe Android Sign-In Browser", color = EmeraldAndroid)
        }
      }
    }
  }
}

@Composable
private fun LiveVncCanvasSurface(
  connectionState: VncConnectionState.Connected,
  frameState: VncFrameState,
  vncClient: VncClient,
  onDisconnect: () -> Unit,
  onLaunchLinuxAppInVnc: (String) -> Unit,
  onOpenSafeBrowser: (String) -> Unit,
) {
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }
  var rightClickMode by remember { mutableStateOf(false) }
  var showKeyboardSheet by remember { mutableStateOf(false) }
  var showAppsSheet by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
    val bmp = frameState.bitmap
    if (bmp != null && frameState.width > 0 && frameState.height > 0) {
      Canvas(
        modifier =
          Modifier.fillMaxSize()
            .clipToBounds()
            .pointerInput(connectionState.width, connectionState.height, scale, offset) {
              detectTransformGestures { _, pan, zoom, _ ->
                val newScale = (scale * zoom).coerceIn(1f, 4f)
                scale = newScale
                offset = if (newScale == 1f) Offset.Zero else offset + pan
              }
            }
            .pointerInput(connectionState.width, connectionState.height, rightClickMode, scale, offset) {
              detectTapGestures(
                onTap = { tap ->
                  val fbCoord =
                    mapTapToFramebuffer(
                      tap = tap,
                      viewWidth = size.width.toFloat(),
                      viewHeight = size.height.toFloat(),
                      fbWidth = connectionState.width.toFloat(),
                      fbHeight = connectionState.height.toFloat(),
                      scale = scale,
                      offset = offset,
                    )
                  val btnMask = if (rightClickMode) 4 else 1
                  vncClient.sendPointerEvent(fbCoord.x, fbCoord.y, btnMask)
                  vncClient.sendPointerEvent(fbCoord.x, fbCoord.y, 0)
                },
                onLongPress = { tap ->
                  val fbCoord =
                    mapTapToFramebuffer(
                      tap = tap,
                      viewWidth = size.width.toFloat(),
                      viewHeight = size.height.toFloat(),
                      fbWidth = connectionState.width.toFloat(),
                      fbHeight = connectionState.height.toFloat(),
                      scale = scale,
                      offset = offset,
                    )
                  vncClient.sendPointerEvent(fbCoord.x, fbCoord.y, 4) // right click
                  vncClient.sendPointerEvent(fbCoord.x, fbCoord.y, 0)
                },
              )
            }
      ) {
        val fitScale =
          minOf(
            size.width / frameState.width.toFloat(),
            size.height / frameState.height.toFloat(),
          ) * scale
        val drawW = (frameState.width * fitScale).roundToInt().coerceAtLeast(1)
        val drawH = (frameState.height * fitScale).roundToInt().coerceAtLeast(1)
        val originX = ((size.width - drawW) / 2f + offset.x).roundToInt()
        val originY = ((size.height - drawH) / 2f + offset.y).roundToInt()

        @Suppress("UNUSED_VARIABLE") val ver = frameState.frameVersion
        drawImage(
          image = bmp.asImageBitmap(),
          dstOffset = IntOffset(originX, originY),
          dstSize = IntSize(drawW, drawH),
          filterQuality = FilterQuality.Low,
        )
      }
    }

    // Top minimal HUD
    Surface(
      color = ObsidianBg.copy(alpha = 0.78f),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text =
            "${connectionState.desktopName} · ${connectionState.width}x${connectionState.height}",
          style = MaterialTheme.typography.labelSmall,
          color = CyanLinux,
        )
        if (scale > 1.05f) {
          Text(
            text = "${"%.1f".format(scale)}x",
            style = MaterialTheme.typography.labelSmall,
            color = AmberTelemetry,
          )
        }
      }
    }

    // Bottom Floating Control Dock + Slide-up On-Screen Desktop Keyboard
    Column(
      modifier = Modifier.align(Alignment.BottomCenter),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        color = SlateSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier =
          Modifier
            .then(if (showKeyboardSheet) Modifier else Modifier.navigationBarsPadding())
            .padding(horizontal = 12.dp, vertical = 8.dp),
      ) {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          item {
            Button(
              onClick = { showAppsSheet = true },
              colors = ButtonDefaults.buttonColors(containerColor = CyanLinux, contentColor = ObsidianBg),
            ) {
              Icon(Icons.Filled.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Linux Apps", fontWeight = FontWeight.SemiBold)
            }
          }
          item {
            FilterChip(
              selected = showKeyboardSheet,
              onClick = { showKeyboardSheet = !showKeyboardSheet },
              label = { Text("Keyboard") },
              leadingIcon = { Icon(Icons.Filled.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = CyanLinuxContainer,
                  selectedLabelColor = CyanLinux,
                ),
            )
          }
          item {
            FilterChip(
              selected = rightClickMode,
              onClick = { rightClickMode = !rightClickMode },
              label = { Text(if (rightClickMode) "R-Click" else "L-Click") },
              leadingIcon = { Icon(Icons.Filled.Mouse, contentDescription = null, modifier = Modifier.size(16.dp)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = AmberTelemetry,
                  selectedLabelColor = ObsidianBg,
                ),
            )
          }
          item {
            OutlinedButton(onClick = { onOpenSafeBrowser("https://accounts.google.com") }) {
              Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldAndroid, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Safe Login", color = EmeraldAndroid)
            }
          }
          item {
            OutlinedButton(
              onClick = {
                scale = 1f
                offset = Offset.Zero
              }
            ) {
              Text("Reset")
            }
          }
          item {
            Button(
              onClick = onDisconnect,
              colors = ButtonDefaults.buttonColors(containerColor = RoseError, contentColor = ObsidianBg),
            ) {
              Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Exit")
            }
          }
        }
      }

      AnimatedVisibility(visible = showKeyboardSheet) {
        OnScreenDesktopKeyboard(
          onKeyEvent = { evt ->
            vncClient.sendKeyPress(
              keySym = evt.x11KeySym,
              ctrl = evt.ctrl,
              alt = evt.alt,
            )
          },
          onClose = { showKeyboardSheet = false },
        )
      }
    }
  }

  if (showAppsSheet) {
    AlertDialog(
      onDismissRequest = { showAppsSheet = false },
      containerColor = SlateSurface,
      title = { Text("Launch Linux Suite App", color = TextPrimary) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LinuxDistroGuide.quickLaunchApps.forEach { preset ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SlateElevated,
              border = BorderStroke(1.dp, SlateBorder),
              onClick = {
                onLaunchLinuxAppInVnc(preset.launchCommand)
                showAppsSheet = false
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(preset.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                  Text(preset.ramHint, style = MaterialTheme.typography.labelSmall, color = AmberTelemetry)
                }
                Text(preset.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAppsSheet = false }) { Text("Close", color = CyanLinux) }
      },
    )
  }
}

private fun mapTapToFramebuffer(
  tap: Offset,
  viewWidth: Float,
  viewHeight: Float,
  fbWidth: Float,
  fbHeight: Float,
  scale: Float,
  offset: Offset,
): IntOffset {
  val fitScale = minOf(viewWidth / fbWidth, viewHeight / fbHeight) * scale
  val drawW = fbWidth * fitScale
  val drawH = fbHeight * fitScale
  val originX = (viewWidth - drawW) / 2f + offset.x
  val originY = (viewHeight - drawH) / 2f + offset.y
  val x = ((tap.x - originX) / fitScale).roundToInt().coerceIn(0, (fbWidth - 1).toInt().coerceAtLeast(0))
  val y = ((tap.y - originY) / fitScale).roundToInt().coerceIn(0, (fbHeight - 1).toInt().coerceAtLeast(0))
  return IntOffset(x, y)
}

@Composable
private fun DistroAndInstallerTabContent(
  telemetry: DeviceTelemetry,
  installOptions: LinuxInstallOptions,
  watchingForVnc: Boolean,
  shellOutput: String,
  onUpdateInstallOptions: ((LinuxInstallOptions) -> LinuxInstallOptions) -> Unit,
  onStartLinuxInstall: () -> Unit,
  onToggleWatchForVnc: () -> Unit,
  onCopyText: (String, String) -> Unit,
  onOpenTermux: () -> Unit,
  onOpenSafeBrowser: (String) -> Unit,
  onRunShellCommand: (String) -> Unit,
) {
  var customShellCmd by remember { mutableStateOf("") }
  val generatedScript =
    remember(installOptions) { LinuxDistroGuide.buildInstallScript(installOptions) }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .widthIn(max = 640.dp)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // One-Tap Linux & Creative Suite Installer Card
    Card(
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.5.dp, CyanLinux.copy(alpha = 0.65f)),
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          "Real Linux Suite Installer (Vivo Y21A Tuned)",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
        Text(
          text =
            "Select your desktop apps below. Blender enables VirGL + OpenGL 3.3 smooth mode on Debian ARM64; Alpine Lite gives maximum free RAM.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = installOptions.useDebianForBlender || installOptions.includeBlender,
            onClick = {
              onUpdateInstallOptions {
                it.copy(useDebianForBlender = true, includeBlender = true)
              }
            },
            label = { Text("Debian + Blender") },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = CyanLinuxContainer,
                selectedLabelColor = CyanLinux,
              ),
          )
          FilterChip(
            selected = !installOptions.useDebianForBlender && !installOptions.includeBlender,
            onClick = {
              onUpdateInstallOptions {
                it.copy(useDebianForBlender = false, includeBlender = false)
              }
            },
            label = { Text("Alpine Ultra-Light") },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = EmeraldAndroidContainer,
                selectedLabelColor = EmeraldAndroid,
              ),
          )
        }

        InstallToggleRow(
          label = "Blender 3D (VirGL OpenGL 3.3 · 4-Thread Smooth)",
          checked = installOptions.includeBlender,
          onCheckedChange = { checked ->
            onUpdateInstallOptions {
              it.copy(
                includeBlender = checked,
                useDebianForBlender = if (checked) true else it.useDebianForBlender,
              )
            }
          },
        )
        InstallToggleRow(
          label = "GIMP Image Editor (Low-RAM Tile Cache)",
          checked = installOptions.includeGimp,
          onCheckedChange = { checked ->
            onUpdateInstallOptions { it.copy(includeGimp = checked) }
          },
        )
        InstallToggleRow(
          label = "LibreOffice (Writer, Calc, Impress)",
          checked = installOptions.includeLibreOffice,
          onCheckedChange = { checked ->
            onUpdateInstallOptions { it.copy(includeLibreOffice = checked) }
          },
        )
        InstallToggleRow(
          label = "Chromium (ANGLE GLES Hardware Accelerated)",
          checked = installOptions.includeChromium,
          onCheckedChange = { checked ->
            onUpdateInstallOptions { it.copy(includeChromium = checked) }
          },
        )
        InstallToggleRow(
          label = "VLC Media + Python3 + Git + htop + Thunar",
          checked = installOptions.includeDevAndMedia,
          onCheckedChange = { checked ->
            onUpdateInstallOptions { it.copy(includeDevAndMedia = checked) }
          },
        )

        Button(
          onClick = onStartLinuxInstall,
          colors = ButtonDefaults.buttonColors(containerColor = CyanLinux, contentColor = ObsidianBg),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("install_linux_now_button"),
        ) {
          Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (telemetry.isTermuxInstalled) {
              "Copy Script & Launch Termux + Auto-VNC"
            } else {
              "Copy Script & Get Termux"
            },
            fontWeight = FontWeight.Bold,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { onCopyText("Linux Desktop Install Script", generatedScript) },
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.weight(1f).testTag("copy_bootstrap_script_button"),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = CyanLinux, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copy Script", color = CyanLinux)
          }
          OutlinedButton(
            onClick = onToggleWatchForVnc,
            border = BorderStroke(1.dp, if (watchingForVnc) AmberTelemetry else EmeraldAndroid),
            modifier = Modifier.weight(1f).testTag("watch_vnc_button"),
          ) {
            Text(
              if (watchingForVnc) "Watching :5901…" else "Auto-Connect VNC",
              color = if (watchingForVnc) AmberTelemetry else EmeraldAndroid,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = SlateElevated,
          border = BorderStroke(1.dp, SlateBorder),
        ) {
          Text(
            text =
              "Install Tip: Tap above to copy & open Termux -> run 'termux-setup-storage' once, then long-press inside Termux -> Paste -> Enter. DualBoot OS will auto-connect as soon as :5901 starts!",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(10.dp),
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = ObsidianBg,
          border = BorderStroke(1.dp, SlateBorder),
        ) {
          Text(
            text = generatedScript,
            style = MaterialTheme.typography.labelSmall,
            color = CyanLinux,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    Text(
      text = "DISTRO COMPARISON FOR VIVO Y21A (3GB RAM)",
      style = MaterialTheme.typography.labelLarge,
      color = CyanLinux,
    )

    LinuxDistroGuide.distroRecommendations.forEach { distro ->
      Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (distro.recommended) CyanLinux else SlateBorder),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              distro.name,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              modifier = Modifier.weight(1f),
            )
            if (distro.supportsNativeBlender) {
              Surface(color = CyanLinuxContainer, shape = RoundedCornerShape(6.dp)) {
                Text(
                  "BLENDER READY",
                  style = MaterialTheme.typography.labelSmall,
                  color = CyanLinux,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
              }
            }
          }
          Text(
            text = "${distro.baseRamMb} · ${distro.diskSize}",
            style = MaterialTheme.typography.labelSmall,
            color = AmberTelemetry,
          )
          Text(distro.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
      }
    }

    // Safe Chromium & Blender Performance Rules
    Card(
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, EmeraldAndroid.copy(alpha = 0.45f)),
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Safe Login & Smooth 3GB Performance Rules",
          style = MaterialTheme.typography.titleMedium,
          color = EmeraldAndroid,
        )
        LinuxDistroGuide.safeLoginChecklist.forEach { item ->
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = EmeraldAndroid,
              modifier = Modifier.size(16.dp).padding(top = 2.dp),
            )
            Text(item, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onOpenSafeBrowser("https://accounts.google.com") },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAndroid, contentColor = ObsidianBg),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Safe Browser", fontWeight = FontWeight.SemiBold)
          }
          OutlinedButton(
            onClick = onOpenTermux,
            border = BorderStroke(1.dp, CyanLinux),
            modifier = Modifier.weight(1f).testTag("open_termux_button"),
          ) {
            Icon(Icons.Filled.Terminal, contentDescription = null, tint = CyanLinux, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (telemetry.isTermuxInstalled) "Open Termux" else "Get Termux", color = CyanLinux)
          }
        }
      }
    }

    // Local Android Shell Diagnostics
    Card(
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, SlateBorder),
      colors = CardDefaults.cardColors(containerColor = SlateSurface),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          "Local Device Shell Inspector (/system/bin/sh)",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val quickCmds =
            listOf(
              "uname -a" to "uname -a",
              "RAM" to "cat /proc/meminfo | head -n 5",
              "CPU" to "getprop ro.hardware",
              "Storage" to "df -h /data",
            )
          items(quickCmds) { (label, cmd) ->
            OutlinedButton(onClick = { onRunShellCommand(cmd) }) { Text(label, color = CyanLinux) }
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = customShellCmd,
            onValueChange = { customShellCmd = it },
            placeholder = { Text("Enter shell command (e.g. id)", color = TextMuted) },
            singleLine = true,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanLinux,
                unfocusedBorderColor = SlateBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
              ),
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = { onRunShellCommand(customShellCmd) },
            colors = ButtonDefaults.buttonColors(containerColor = CyanLinux, contentColor = ObsidianBg),
          ) {
            Text("Run")
          }
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = ObsidianBg,
          border = BorderStroke(1.dp, SlateBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = shellOutput,
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldAndroid,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun InstallToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable { onCheckedChange(!checked) }
        .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        CheckboxDefaults.colors(
          checkedColor = CyanLinux,
          uncheckedColor = SlateBorder,
          checkmarkColor = ObsidianBg,
        ),
    )
    Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
  }
}

@Composable
private fun BootloaderArchitectureTabContent() {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .widthIn(max = 640.dp)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "VIVO Y21A DUAL-BOOT ARCHITECTURE & REQUIREMENTS",
      style = MaterialTheme.typography.labelLarge,
      color = CyanLinux,
    )
    LinuxDistroGuide.vivoY21aArchitectureSections.forEach { section ->
      Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SlateBorder),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(section.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
          Text(section.subtitle, style = MaterialTheme.typography.labelSmall, color = AmberTelemetry)
          section.bullets.forEach { bullet ->
            Text("• $bullet", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
        }
      }
    }
  }
}

@Composable
private fun AddVncProfileDialog(
  onDismiss: () -> Unit,
  onSave: (VncProfile) -> Unit,
) {
  var name by remember { mutableStateOf("Custom Linux VNC") }
  var host by remember { mutableStateOf("127.0.0.1") }
  var portText by remember { mutableStateOf("5901") }
  var password by remember { mutableStateOf("") }
  var lowRam16Bit by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SlateSurface,
    title = { Text("Add VNC Connection", color = TextPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Profile Name") },
          singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("Host / IP") },
            singleLine = true,
            modifier = Modifier.weight(2f),
          )
          OutlinedTextField(
            value = portText,
            onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Port") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("VNC Password (optional)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("16-bit RGB565 Low-RAM Mode", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
          Switch(
            checked = lowRam16Bit,
            onCheckedChange = { lowRam16Bit = it },
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = CyanLinux),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            VncProfile(
              id = "custom_${System.currentTimeMillis()}",
              name = name.ifBlank { "Linux VNC" },
              host = host.ifBlank { "127.0.0.1" },
              port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 5901,
              password = password,
              lowRam16Bit = lowRam16Bit,
              distroTag = if (lowRam16Bit) "RGB565 Smooth" else "32-bit Full",
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = CyanLinux, contentColor = ObsidianBg),
      ) {
        Text("Save Profile")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
    },
  )
}
