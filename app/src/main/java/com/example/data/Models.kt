package com.example.data

import androidx.compose.ui.graphics.ImageBitmap

data class VncProfile(
  val id: String,
  val name: String,
  val host: String,
  val port: Int,
  val password: String = "",
  val lowRam16Bit: Boolean = true,
  val distroTag: String = "Alpine aarch64",
)

data class InstalledAppInfo(
  val label: String,
  val packageName: String,
  val activityName: String,
  val iconImageBitmap: ImageBitmap?,
  val isSystemApp: Boolean,
  val categoryHint: AppCategoryHint,
)

enum class AppCategoryHint {
  BROWSER_TOOLS,
  COMMUNICATION,
  SYSTEM,
  OTHER,
}

data class DeviceTelemetry(
  val modelName: String,
  val hardwareName: String,
  val abiSummary: String,
  val androidVersion: String,
  val totalRamMb: Long,
  val availableRamMb: Long,
  val isLowRamState: Boolean,
  val freeStorageGb: Float,
  val totalStorageGb: Float,
  val batteryPercent: Int,
  val isCharging: Boolean,
  val isDefaultLauncher: Boolean,
  val isTermuxInstalled: Boolean,
) {
  val usedRamMb: Long get() = (totalRamMb - availableRamMb).coerceAtLeast(0L)
  val ramUsedFraction: Float
    get() = if (totalRamMb > 0L) (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f
}

data class BootPreferences(
  val askOnBoot: Boolean = true,
  val lowRamSmoothMode: Boolean = true,
  val pinnedPackages: Set<String> = emptySet(),
  val vncProfiles: List<VncProfile> = defaultVncProfiles(),
  val selectedVncProfileId: String = "alpine_local",
)

enum class LinuxAppStatus {
  LIVE_IN_VNC,
  VNC_STANDBY,
  INSTALLED_LOCAL,
  NOT_INSTALLED,
}

data class DetectedLinuxApp(
  val id: String,
  val name: String,
  val summary: String,
  val launchCommand: String,
  val ramHint: String,
  val status: LinuxAppStatus,
  val environmentLabel: String,
)

fun defaultVncProfiles(): List<VncProfile> =
  listOf(
    VncProfile(
      id = "alpine_local",
      name = "Alpine Linux Local (Vivo Y21A)",
      host = "127.0.0.1",
      port = 5901,
      password = "",
      lowRam16Bit = true,
      distroTag = "Alpine 3.21 + Openbox",
    ),
    VncProfile(
      id = "alpine_display2",
      name = "Alpine Chromium Direct (:2)",
      host = "127.0.0.1",
      port = 5902,
      password = "",
      lowRam16Bit = true,
      distroTag = "Chromium GLES + TigerVNC",
    ),
    VncProfile(
      id = "lan_workstation",
      name = "LAN Linux Workstation",
      host = "192.168.1.100",
      port = 5900,
      password = "",
      lowRam16Bit = true,
      distroTag = "Remote RFB 3.8",
    ),
  )
