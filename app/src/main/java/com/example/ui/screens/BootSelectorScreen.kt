package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BootPreferences
import com.example.data.DeviceTelemetry
import com.example.ui.theme.AmberTelemetry
import com.example.ui.theme.CyanLinux
import com.example.ui.theme.CyanLinuxContainer
import com.example.ui.theme.EmeraldAndroid
import com.example.ui.theme.EmeraldAndroidContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BootSelectorScreen(
  telemetry: DeviceTelemetry,
  preferences: BootPreferences,
  installedAppsCount: Int,
  activeVncPorts: List<Int>,
  onBootAndroidLauncher: () -> Unit,
  onBootDexDesktop: () -> Unit,
  onBootLinuxVnc: () -> Unit,
  onOpenArchitecture: () -> Unit,
  onOpenDefaultHomeSettings: () -> Unit,
  onToggleAskOnBoot: (Boolean) -> Unit,
  onToggleLowRamMode: (Boolean) -> Unit,
) {
  var visible by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { visible = true }

  Scaffold(
    containerColor = ObsidianBg,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Hero Bootloader Banner
        Card(
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, SlateBorder),
          colors = CardDefaults.cardColors(containerColor = SlateSurface),
        ) {
          Box(modifier = Modifier.fillMaxWidth().height(156.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_dualboot_hero),
              contentDescription = "Dual-Boot OS Hardware Banner",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.92f))
                    )
                  )
            )
            Column(
              modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Surface(
                color = CyanLinuxContainer.copy(alpha = 0.88f),
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = stringResource(R.string.boot_header_tag),
                  style = MaterialTheme.typography.labelSmall,
                  color = CyanLinux,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
              Text(
                text = stringResource(R.string.boot_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
              )
            }
          }
        }

        // Live Device Telemetry Strip (Vivo Y21A / Active Device)
        Card(
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, SlateBorder),
          colors = CardDefaults.cardColors(containerColor = SlateSurface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Memory,
                  contentDescription = null,
                  tint = AmberTelemetry,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = "${telemetry.modelName} · ${telemetry.abiSummary}",
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
              }
              Surface(
                color = SlateElevated,
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = "${telemetry.batteryPercent}%",
                  style = MaterialTheme.typography.labelLarge,
                  color = EmeraldAndroid,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }

            LinearProgressIndicator(
              progress = { telemetry.ramUsedFraction },
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
              color = if (telemetry.ramUsedFraction > 0.8f) AmberTelemetry else CyanLinux,
              trackColor = SlateElevated,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  "RAM Free: ${telemetry.availableRamMb} MB / ${telemetry.totalRamMb} MB",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
              Text(
                text =
                  "Storage Free: ${"%.1f".format(telemetry.freeStorageGb)} GB",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
          }
        }

        // Default Launcher Activation Bar
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = if (telemetry.isDefaultLauncher) EmeraldAndroidContainer else SlateElevated,
          border =
            BorderStroke(
              1.dp,
              if (telemetry.isDefaultLauncher) EmeraldAndroid.copy(alpha = 0.5f) else SlateBorder,
            ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector =
                  if (telemetry.isDefaultLauncher) Icons.Filled.CheckCircle else Icons.Filled.Home,
                contentDescription = null,
                tint = if (telemetry.isDefaultLauncher) EmeraldAndroid else AmberTelemetry,
              )
              Column {
                Text(
                  text =
                    if (telemetry.isDefaultLauncher) {
                      stringResource(R.string.default_launcher_active)
                    } else {
                      stringResource(R.string.set_default_launcher)
                    },
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
                Text(
                  text =
                    if (telemetry.isDefaultLauncher) {
                      "Home key opens this Dual-Boot menu"
                    } else {
                      "Set DualBoot OS as Home app to prompt on unlock/Home"
                    },
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
            if (!telemetry.isDefaultLauncher) {
              Spacer(modifier = Modifier.width(8.dp))
              Button(
                onClick = onOpenDefaultHomeSettings,
                modifier = Modifier.testTag("set_default_launcher_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AmberTelemetry, contentColor = ObsidianBg),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              ) {
                Text("Set", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }

        // Boot Option 1: Android 17 Style Custom Launcher
        AnimatedVisibility(
          visible = visible,
          enter = fadeIn() + slideInVertically { it / 4 },
        ) {
          BootEnvironmentCard(
            title = stringResource(R.string.boot_android_title),
            badge = "ANDROID 17 UI · $installedAppsCount APPS",
            description = stringResource(R.string.boot_android_desc),
            accentColor = EmeraldAndroid,
            containerColor = EmeraldAndroidContainer,
            icon = Icons.Filled.Android,
            actionLabel = "Boot Android Launcher",
            testTag = "boot_android_card",
            onClick = onBootAndroidLauncher,
          )
        }

        // Boot Option 1b: Samsung DeX-style Android 17 Desktop Mode
        AnimatedVisibility(
          visible = visible,
          enter = fadeIn() + slideInVertically { it / 3 },
        ) {
          BootEnvironmentCard(
            title = "Android 17 DeX Desktop",
            badge = "RESIZABLE WINDOWS + KEYBOARD",
            description =
              "Samsung DeX-style desktop taskbar, draggable/resizable floating windows, on-screen keyboard, and OS freeform app launching.",
            accentColor = AmberTelemetry,
            containerColor = SlateElevated,
            icon = Icons.Filled.DeveloperBoard,
            actionLabel = "Boot DeX Desktop",
            testTag = "boot_dex_card",
            onClick = onBootDexDesktop,
          )
        }

        // Boot Option 2: Alpine Linux + VNC + Chromium
        AnimatedVisibility(
          visible = visible,
          enter = fadeIn() + slideInVertically { it / 3 },
        ) {
          val portStatus =
            if (activeVncPorts.isNotEmpty()) {
              "VNC LIVE ON :${activeVncPorts.first()}"
            } else {
              "ALPINE AARCH64 + VNC"
            }
          BootEnvironmentCard(
            title = stringResource(R.string.boot_linux_title),
            badge = portStatus,
            description = stringResource(R.string.boot_linux_desc),
            accentColor = CyanLinux,
            containerColor = CyanLinuxContainer,
            icon = Icons.Filled.Terminal,
            actionLabel = "Boot Linux & VNC",
            testTag = "boot_linux_card",
            onClick = onBootLinuxVnc,
          )
        }

        // Boot Preferences & Vivo Y21A Smooth Tuning
        Card(
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, SlateBorder),
          colors = CardDefaults.cardColors(containerColor = SlateSurface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.Speed, contentDescription = null, tint = CyanLinux)
                Column {
                  Text(
                    "Low-RAM Smooth Mode (RGB565)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                  )
                  Text(
                    "Halves VNC framebuffer RAM for Helio P22 / 3GB devices",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                  )
                }
              }
              Switch(
                checked = preferences.lowRamSmoothMode,
                onCheckedChange = onToggleLowRamMode,
                modifier = Modifier.testTag("low_ram_mode_switch"),
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = CyanLinux,
                  ),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = EmeraldAndroid)
                Column {
                  Text(
                    "Always Ask Dual-Boot on Open",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                  )
                  Text(
                    "Show Android / Linux selector every time launcher opens",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                  )
                }
              }
              Switch(
                checked = preferences.askOnBoot,
                onCheckedChange = onToggleAskOnBoot,
                modifier = Modifier.testTag("ask_on_boot_switch"),
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = EmeraldAndroid,
                  ),
              )
            }

            OutlinedButton(
              onClick = onOpenArchitecture,
              modifier = Modifier.fillMaxWidth().testTag("open_architecture_button"),
              border = BorderStroke(1.dp, SlateBorder),
            ) {
              Icon(
                Icons.Filled.DeveloperBoard,
                contentDescription = null,
                tint = CyanLinux,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                "Vivo Y21A Dual-Boot Architecture & Distro Guide",
                color = TextPrimary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BootEnvironmentCard(
  title: String,
  badge: String,
  description: String,
  accentColor: Color,
  containerColor: Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  actionLabel: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = SlateSurface),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(46.dp).clip(CircleShape).background(containerColor),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = accentColor,
              modifier = Modifier.size(26.dp),
            )
          }
          Column {
            Surface(
              color = containerColor,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
          }
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = actionLabel,
          tint = accentColor,
        )
      }

      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
    }
  }
}
