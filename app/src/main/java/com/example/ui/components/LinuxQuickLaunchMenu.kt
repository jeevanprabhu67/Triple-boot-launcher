package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DetectedLinuxApp
import com.example.data.LinuxAppStatus
import com.example.ui.theme.AmberTelemetry
import com.example.ui.theme.CyanLinux
import com.example.ui.theme.CyanLinuxContainer
import com.example.ui.theme.EmeraldAndroid
import com.example.ui.theme.EmeraldAndroidContainer
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LinuxQuickLaunchMenu(
  detectedApps: List<DetectedLinuxApp>,
  activeVncPorts: List<Int>,
  isVncConnected: Boolean,
  onRescan: () -> Unit,
  onLaunchApp: (DetectedLinuxApp) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(true) }

  val readyCount =
    remember(detectedApps) {
      detectedApps.count {
        it.status == LinuxAppStatus.LIVE_IN_VNC ||
          it.status == LinuxAppStatus.VNC_STANDBY ||
          it.status == LinuxAppStatus.INSTALLED_LOCAL
      }
    }

  val statusSummary =
    when {
      isVncConnected -> "VNC Session Live · 1-Tap Launch"
      activeVncPorts.isNotEmpty() -> "VNC :${activeVncPorts.first()} Ready · Auto-Connect"
      else -> "$readyCount Apps Configured · Tap to Start"
    }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = SlateSurface.copy(alpha = 0.90f),
    border =
      BorderStroke(
        1.dp,
        if (isVncConnected || activeVncPorts.isNotEmpty()) CyanLinux.copy(alpha = 0.55f)
        else SlateBorder,
      ),
    modifier = modifier.fillMaxWidth().testTag("linux_quick_launch_menu"),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("linux_quick_launch_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier.size(9.dp)
                .clip(CircleShape)
                .background(
                  when {
                    isVncConnected -> EmeraldAndroid
                    activeVncPorts.isNotEmpty() -> CyanLinux
                    else -> AmberTelemetry
                  }
                )
          )
          Column {
            Text(
              text = "LINUX QUICK LAUNCH (VNC)",
              style = MaterialTheme.typography.labelSmall,
              color = CyanLinux,
            )
            Text(
              text = statusSummary,
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onRescan,
            modifier = Modifier.size(30.dp).testTag("rescan_linux_apps_button"),
          ) {
            Icon(
              Icons.Filled.Refresh,
              contentDescription = "Detect Linux apps",
              tint = CyanLinux,
              modifier = Modifier.size(16.dp),
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = "Toggle Linux Quick Launch",
            tint = TextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      AnimatedVisibility(visible = expanded) {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.padding(top = 10.dp),
        ) {
          items(detectedApps, key = { it.id }) { app ->
            LinuxQuickLaunchCard(app = app, onClick = { onLaunchApp(app) })
          }
        }
      }
    }
  }
}

@Composable
private fun LinuxQuickLaunchCard(
  app: DetectedLinuxApp,
  onClick: () -> Unit,
) {
  val (badgeText, badgeColor, bgColor) =
    when (app.status) {
      LinuxAppStatus.LIVE_IN_VNC -> Triple("LIVE", EmeraldAndroid, EmeraldAndroidContainer)
      LinuxAppStatus.VNC_STANDBY -> Triple("1-TAP VNC", CyanLinux, CyanLinuxContainer)
      LinuxAppStatus.INSTALLED_LOCAL -> Triple("READY", AmberTelemetry, SlateElevated)
      LinuxAppStatus.NOT_INSTALLED -> Triple("SETUP", TextMuted, SlateElevated)
    }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = SlateElevated.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
    onClick = onClick,
    modifier = Modifier.width(134.dp).testTag("quick_launch_linux_${app.id}"),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = iconForLinuxApp(app.id),
          contentDescription = app.name,
          tint = badgeColor,
          modifier = Modifier.size(20.dp),
        )
        Surface(color = bgColor, shape = RoundedCornerShape(6.dp)) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
      }

      Text(
        text = app.name,
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          Icons.Filled.PlayArrow,
          contentDescription = null,
          tint = Color(0xFF94A3B8),
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = app.ramHint,
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          maxLines = 1,
        )
      }
    }
  }
}

private fun iconForLinuxApp(id: String): ImageVector =
  when (id) {
    "blender" -> Icons.Filled.ViewInAr
    "gimp" -> Icons.Filled.Brush
    "libreoffice" -> Icons.Filled.Description
    "chromium" -> Icons.Filled.Language
    "thunar" -> Icons.Filled.Folder
    "terminal" -> Icons.Filled.Terminal
    else -> Icons.Filled.DesktopWindows
  }
