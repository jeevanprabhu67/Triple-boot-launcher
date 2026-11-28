package com.example.ui.screens

import android.graphics.Rect
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.DetectedLinuxApp
import com.example.data.DeviceTelemetry
import com.example.data.InstalledAppInfo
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

enum class DexWindowKind {
  TERMINAL,
  LINUX_SUITE,
  SYSTEM_MONITOR,
  NOTES,
}

data class DexWindowState(
  val id: String,
  val kind: DexWindowKind,
  val title: String,
  val xPx: Float,
  val yPx: Float,
  val widthPx: Float,
  val heightPx: Float,
  val isMinimized: Boolean = false,
  val isMaximized: Boolean = false,
  val zOrder: Int = 1,
)

@Composable
fun DexDesktopScreen(
  telemetry: DeviceTelemetry,
  installedApps: List<InstalledAppInfo>,
  detectedLinuxApps: List<DetectedLinuxApp>,
  shellOutput: String,
  onRunShellCommand: (String) -> Unit,
  onLaunchAndroidAppFreeform: (String, String, Rect?) -> Unit,
  onQuickLaunchLinuxApp: (DetectedLinuxApp) -> Unit,
  onOpenSystemSettings: (String) -> Unit,
  onOpenVncWorkspace: () -> Unit,
  onExitToLauncher: () -> Unit,
  onOpenBootMenu: () -> Unit,
) {
  var showStartMenu by remember { mutableStateOf(false) }
  var showKeyboard by remember { mutableStateOf(false) }
  var launchAndroidInFreeform by remember { mutableStateOf(true) }
  var startSearch by remember { mutableStateOf("") }
  var activeWindowId by remember { mutableStateOf("win_terminal") }
  var zCounter by remember { mutableIntStateOf(4) }
  var terminalInput by remember { mutableStateOf("") }
  var notesText by remember {
    mutableStateOf("Vivo Y21A DeX Workspace\n• Drag window bars to move\n• Drag bottom-right corner to resize\n• Tap Keyboard for on-screen typing")
  }
  var currentTime by remember { mutableStateOf("") }

  LaunchedEffect(Unit) {
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    while (true) {
      currentTime = fmt.format(Date())
      delay(15_000L)
    }
  }

  val windows = remember {
    mutableStateListOf(
      DexWindowState(
        id = "win_terminal",
        kind = DexWindowKind.TERMINAL,
        title = "Android Shell",
        xPx = 28f,
        yPx = 28f,
        widthPx = 640f,
        heightPx = 500f,
        zOrder = 3,
      ),
      DexWindowState(
        id = "win_linux",
        kind = DexWindowKind.LINUX_SUITE,
        title = "Linux VNC Apps",
        xPx = 76f,
        yPx = 120f,
        widthPx = 620f,
        heightPx = 460f,
        isMinimized = false,
        zOrder = 2,
      ),
      DexWindowState(
        id = "win_sysmon",
        kind = DexWindowKind.SYSTEM_MONITOR,
        title = "DeX System & Freeform",
        xPx = 110f,
        yPx = 220f,
        widthPx = 600f,
        heightPx = 430f,
        isMinimized = true,
        zOrder = 1,
      ),
    )
  }

  fun focusWindow(id: String) {
    activeWindowId = id
    zCounter += 1
    val idx = windows.indexOfFirst { it.id == id }
    if (idx >= 0) {
      windows[idx] = windows[idx].copy(isMinimized = false, zOrder = zCounter)
    }
  }

  fun openOrRestoreWindow(kind: DexWindowKind, title: String) {
    val existing = windows.indexOfFirst { it.kind == kind }
    zCounter += 1
    if (existing >= 0) {
      windows[existing] = windows[existing].copy(isMinimized = false, zOrder = zCounter)
      activeWindowId = windows[existing].id
    } else {
      val newId = "win_${kind.name.lowercase()}_${System.currentTimeMillis()}"
      windows.add(
        DexWindowState(
          id = newId,
          kind = kind,
          title = title,
          xPx = 48f,
          yPx = 48f,
          widthPx = 640f,
          heightPx = 480f,
          zOrder = zCounter,
        )
      )
      activeWindowId = newId
    }
    showStartMenu = false
  }

  BackHandler {
    when {
      showKeyboard -> showKeyboard = false
      showStartMenu -> showStartMenu = false
      else -> onExitToLauncher()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Image(
      painter = painterResource(id = R.drawable.img_launcher_wallpaper),
      contentDescription = null,
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop,
    )
    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.68f)))

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        Column {
          AnimatedVisibility(visible = showKeyboard) {
            OnScreenDesktopKeyboard(
              onKeyEvent = { evt ->
                val activeKind = windows.firstOrNull { it.id == activeWindowId }?.kind
                if (activeKind == DexWindowKind.NOTES) {
                  when {
                    evt.x11KeySym == 0xFF08 -> if (notesText.isNotEmpty()) notesText = notesText.dropLast(1)
                    evt.text != null -> notesText += evt.text
                  }
                } else {
                  when {
                    evt.x11KeySym == 0xFF08 ->
                      if (terminalInput.isNotEmpty()) terminalInput = terminalInput.dropLast(1)
                    evt.x11KeySym == 0xFF0D -> {
                      onRunShellCommand(terminalInput)
                      terminalInput = ""
                    }
                    evt.text != null -> terminalInput += evt.text
                  }
                }
              },
              onClose = { showKeyboard = false },
            )
          }

          // DeX Desktop Taskbar
          Surface(
            color = SlateSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().testTag("dex_taskbar"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (showStartMenu) EmeraldAndroid else EmeraldAndroidContainer,
                onClick = { showStartMenu = !showStartMenu },
                modifier = Modifier.testTag("dex_start_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    Icons.Filled.Apps,
                    contentDescription = "DeX Apps Menu",
                    tint = if (showStartMenu) ObsidianBg else EmeraldAndroid,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    "Apps",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (showStartMenu) ObsidianBg else EmeraldAndroid,
                  )
                }
              }

              LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                items(windows, key = { it.id }) { win ->
                  val isActive = win.id == activeWindowId && !win.isMinimized
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) CyanLinuxContainer else SlateElevated,
                    border = BorderStroke(1.dp, if (isActive) CyanLinux else SlateBorder),
                    onClick = { focusWindow(win.id) },
                  ) {
                    Text(
                      text = win.title,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isActive) CyanLinux else TextPrimary,
                      maxLines = 1,
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    )
                  }
                }
              }

              IconButton(
                onClick = { showKeyboard = !showKeyboard },
                modifier = Modifier.size(36.dp).testTag("dex_keyboard_toggle"),
              ) {
                Icon(
                  Icons.Filled.Keyboard,
                  contentDescription = "Toggle On-Screen Keyboard",
                  tint = if (showKeyboard) CyanLinux else TextPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }

              IconButton(
                onClick = onOpenVncWorkspace,
                modifier = Modifier.size(36.dp).testTag("dex_vnc_shortcut"),
              ) {
                Icon(
                  Icons.Filled.DesktopWindows,
                  contentDescription = "Linux VNC",
                  tint = CyanLinux,
                  modifier = Modifier.size(20.dp),
                )
              }

              IconButton(
                onClick = onOpenBootMenu,
                modifier = Modifier.size(36.dp).testTag("dex_boot_shortcut"),
              ) {
                Icon(
                  Icons.Filled.PowerSettingsNew,
                  contentDescription = "Boot Menu",
                  tint = AmberTelemetry,
                  modifier = Modifier.size(19.dp),
                )
              }

              Column(horizontalAlignment = Alignment.End) {
                Text(currentTime.ifEmpty { "DeX" }, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Text("${telemetry.availableRamMb}MB", style = MaterialTheme.typography.labelSmall, color = EmeraldAndroid)
              }
            }
          }
        }
      },
    ) { innerPadding ->
      BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val minWinW = with(density) { 230.dp.toPx() }
        val minWinH = with(density) { 180.dp.toPx() }

        // Desktop Shortcut Strip on top-left when workspace is clear
        Row(
          modifier = Modifier.padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DesktopShortcutChip(Icons.Filled.Terminal, "Shell") {
            openOrRestoreWindow(DexWindowKind.TERMINAL, "Android Shell")
          }
          DesktopShortcutChip(Icons.Filled.DesktopWindows, "Linux Apps") {
            openOrRestoreWindow(DexWindowKind.LINUX_SUITE, "Linux VNC Apps")
          }
          DesktopShortcutChip(Icons.Filled.Memory, "System") {
            openOrRestoreWindow(DexWindowKind.SYSTEM_MONITOR, "DeX System & Freeform")
          }
          DesktopShortcutChip(Icons.Filled.EditNote, "Notes") {
            openOrRestoreWindow(DexWindowKind.NOTES, "Quick Notes")
          }
        }

        // Floating Resizable & Draggable Windows
        windows
          .filterNot { it.isMinimized }
          .sortedBy { it.zOrder }
          .forEach { win ->
            val winW = if (win.isMaximized) maxWidthPx - 16f else win.widthPx.coerceIn(minWinW, maxWidthPx)
            val winH = if (win.isMaximized) maxHeightPx - 16f else win.heightPx.coerceIn(minWinH, maxHeightPx)
            val posX = if (win.isMaximized) 8f else win.xPx.coerceIn(0f, (maxWidthPx - winW).coerceAtLeast(0f))
            val posY = if (win.isMaximized) 8f else win.yPx.coerceIn(0f, (maxHeightPx - winH).coerceAtLeast(0f))

            val winWDp = with(density) { winW.toDp() }
            val winHDp = with(density) { winH.toDp() }
            val isFocused = win.id == activeWindowId

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = SlateSurface.copy(alpha = 0.96f),
              border = BorderStroke(1.5.dp, if (isFocused) CyanLinux else SlateBorder),
              modifier =
                Modifier.offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                  .size(width = winWDp, height = winHDp)
                  .zIndex(win.zOrder.toFloat())
                  .clickable { focusWindow(win.id) }
                  .testTag("dex_window_${win.kind.name.lowercase()}"),
            ) {
              Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                  // Draggable Title Bar
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .background(if (isFocused) SlateElevated else SlateSurface)
                        .pointerInput(win.id, win.isMaximized) {
                          detectDragGestures(
                            onDragStart = { focusWindow(win.id) },
                            onDrag = { change, dragAmount ->
                              change.consume()
                              if (!win.isMaximized) {
                                val idx = windows.indexOfFirst { it.id == win.id }
                                if (idx >= 0) {
                                  val cur = windows[idx]
                                  windows[idx] =
                                    cur.copy(
                                      xPx = (cur.xPx + dragAmount.x).coerceIn(0f, (maxWidthPx - winW).coerceAtLeast(0f)),
                                      yPx = (cur.yPx + dragAmount.y).coerceIn(0f, (maxHeightPx - winH).coerceAtLeast(0f)),
                                    )
                                }
                              }
                            },
                          )
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      modifier = Modifier.weight(1f),
                    ) {
                      Box(
                        modifier =
                          Modifier.size(8.dp)
                            .clip(CircleShape)
                            .background(if (isFocused) CyanLinux else TextMuted)
                      )
                      Text(
                        text = win.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                      IconButton(
                        onClick = {
                          val idx = windows.indexOfFirst { it.id == win.id }
                          if (idx >= 0) windows[idx] = windows[idx].copy(isMinimized = true)
                        },
                        modifier = Modifier.size(28.dp),
                      ) {
                        Icon(Icons.Filled.Minimize, contentDescription = "Minimize", tint = AmberTelemetry, modifier = Modifier.size(16.dp))
                      }
                      IconButton(
                        onClick = {
                          val idx = windows.indexOfFirst { it.id == win.id }
                          if (idx >= 0) windows[idx] = windows[idx].copy(isMaximized = !windows[idx].isMaximized)
                        },
                        modifier = Modifier.size(28.dp),
                      ) {
                        Icon(Icons.Filled.CropSquare, contentDescription = "Maximize", tint = EmeraldAndroid, modifier = Modifier.size(16.dp))
                      }
                      IconButton(
                        onClick = { windows.removeAll { it.id == win.id } },
                        modifier = Modifier.size(28.dp),
                      ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = RoseError, modifier = Modifier.size(16.dp))
                      }
                    }
                  }

                  // Window Content
                  Box(
                    modifier =
                      Modifier.fillMaxSize()
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState()),
                  ) {
                    when (win.kind) {
                      DexWindowKind.TERMINAL ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onRunShellCommand("uname -a") }) { Text("uname", color = CyanLinux) }
                            OutlinedButton(onClick = { onRunShellCommand("cat /proc/meminfo | head -n 4") }) { Text("RAM", color = CyanLinux) }
                            OutlinedButton(onClick = { showKeyboard = true }) { Text("Keys", color = EmeraldAndroid) }
                          }
                          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                              value = terminalInput,
                              onValueChange = { terminalInput = it },
                              placeholder = { Text("Command...", color = TextMuted) },
                              singleLine = true,
                              modifier = Modifier.weight(1f),
                            )
                            Button(
                              onClick = {
                                onRunShellCommand(terminalInput)
                                terminalInput = ""
                              },
                              colors = ButtonDefaults.buttonColors(containerColor = CyanLinux, contentColor = ObsidianBg),
                            ) {
                              Text("Run")
                            }
                          }
                          Surface(color = ObsidianBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(shellOutput, style = MaterialTheme.typography.labelSmall, color = EmeraldAndroid, modifier = Modifier.padding(10.dp))
                          }
                        }

                      DexWindowKind.LINUX_SUITE ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                          Text("One-tap launch through VNC:", style = MaterialTheme.typography.labelSmall, color = CyanLinux)
                          detectedLinuxApps.forEach { app ->
                            Surface(
                              color = SlateElevated,
                              shape = RoundedCornerShape(10.dp),
                              border = BorderStroke(1.dp, SlateBorder),
                              onClick = { onQuickLaunchLinuxApp(app) },
                              modifier = Modifier.fillMaxWidth(),
                            ) {
                              Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                              ) {
                                Column(modifier = Modifier.weight(1f)) {
                                  Text(app.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                  Text(app.ramHint, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Text(app.environmentLabel, style = MaterialTheme.typography.labelSmall, color = CyanLinux)
                              }
                            }
                          }
                        }

                      DexWindowKind.SYSTEM_MONITOR ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                          Text("${telemetry.modelName} · ${telemetry.abiSummary}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                          LinearProgressIndicator(
                            progress = { telemetry.ramUsedFraction },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = CyanLinux,
                            trackColor = SlateElevated,
                          )
                          Text("RAM Free: ${telemetry.availableRamMb} MB / ${telemetry.totalRamMb} MB", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                          Text(
                            "To open real third-party Android apps in OS freeform windows, enable 'Enable freeform windows' in Developer Options.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                          )
                          Button(
                            onClick = { onOpenSystemSettings(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberTelemetry, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth(),
                          ) {
                            Text("Open Developer Options")
                          }
                          OutlinedButton(onClick = onExitToLauncher, modifier = Modifier.fillMaxWidth()) {
                            Text("Switch to Standard Android 17 Launcher", color = EmeraldAndroid)
                          }
                        }

                      DexWindowKind.NOTES ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                          OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text("Desktop Notes (Use On-Screen Keyboard)") },
                            modifier = Modifier.fillMaxWidth(),
                          )
                          OutlinedButton(onClick = { showKeyboard = true }) {
                            Icon(Icons.Filled.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Keyboard")
                          }
                        }
                    }
                  }
                }

                // Bottom-Right Corner Resize Grip
                if (!win.isMaximized) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                      Modifier.align(Alignment.BottomEnd)
                        .size(30.dp)
                        .pointerInput(win.id) {
                          detectDragGestures(
                            onDragStart = { focusWindow(win.id) },
                            onDrag = { change, dragAmount ->
                              change.consume()
                              val idx = windows.indexOfFirst { it.id == win.id }
                              if (idx >= 0) {
                                val cur = windows[idx]
                                windows[idx] =
                                  cur.copy(
                                    widthPx = (cur.widthPx + dragAmount.x).coerceIn(minWinW, (maxWidthPx - cur.xPx).coerceAtLeast(minWinW)),
                                    heightPx = (cur.heightPx + dragAmount.y).coerceIn(minWinH, (maxHeightPx - cur.yPx).coerceAtLeast(minWinH)),
                                  )
                              }
                            },
                          )
                        }
                        .testTag("resize_handle_${win.kind.name.lowercase()}"),
                  ) {
                    Icon(
                      Icons.Filled.DragHandle,
                      contentDescription = "Resize window",
                      tint = CyanLinux.copy(alpha = 0.85f),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

        // Start Menu App Drawer Overlay (Freeform App Launcher)
        AnimatedVisibility(
          visible = showStartMenu,
          modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = SlateSurface.copy(alpha = 0.97f),
            border = BorderStroke(1.5.dp, EmeraldAndroid.copy(alpha = 0.55f)),
            modifier = Modifier.width(340.dp).height((maxHeight * 0.68f).coerceAtLeast(280.dp)).testTag("dex_start_menu"),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("DeX App Launcher", style = MaterialTheme.typography.titleMedium, color = EmeraldAndroid)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("Freeform", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                  Switch(
                    checked = launchAndroidInFreeform,
                    onCheckedChange = { launchAndroidInFreeform = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = EmeraldAndroid),
                  )
                }
              }

              OutlinedTextField(
                value = startSearch,
                onValueChange = { startSearch = it },
                placeholder = { Text("Search Android apps...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldAndroid) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldAndroid, unfocusedBorderColor = SlateBorder),
                modifier = Modifier.fillMaxWidth(),
              )

              val filtered =
                remember(installedApps, startSearch) {
                  val q = startSearch.trim().lowercase()
                  if (q.isEmpty()) installedApps
                  else installedApps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
                }

              LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
              ) {
                items(filtered, key = { "${it.packageName}/${it.activityName}" }) { app ->
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                      Modifier.clip(RoundedCornerShape(12.dp))
                        .clickable {
                          val bounds =
                            if (launchAndroidInFreeform) {
                              Rect(60, 120, (maxWidthPx * 0.85f).roundToInt(), (maxHeightPx * 0.78f).roundToInt())
                            } else {
                              null
                            }
                          onLaunchAndroidAppFreeform(app.packageName, app.activityName, bounds)
                          showStartMenu = false
                        }
                        .padding(6.dp),
                  ) {
                    if (app.iconImageBitmap != null) {
                      Image(
                        bitmap = app.iconImageBitmap,
                        contentDescription = app.label,
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
                      )
                    } else {
                      Icon(Icons.Filled.OpenInNew, contentDescription = app.label, tint = TextSecondary, modifier = Modifier.size(32.dp))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      app.label,
                      style = MaterialTheme.typography.labelSmall,
                      color = TextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      textAlign = TextAlign.Center,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DesktopShortcutChip(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = SlateSurface.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, SlateBorder),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(icon, contentDescription = label, tint = CyanLinux, modifier = Modifier.size(16.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
  }
}
