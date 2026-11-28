package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.AppCategoryHint
import com.example.data.DetectedLinuxApp
import com.example.data.DeviceTelemetry
import com.example.data.InstalledAppInfo
import com.example.data.LinuxAppStatus
import com.example.linux.LinuxDistroGuide
import com.example.linux.LinuxInstallOptions
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceTelemetryManager(private val context: Context) {

  fun readTelemetry(): DeviceTelemetry {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    activityManager.getMemoryInfo(memInfo)
    val totalRamMb = memInfo.totalMem / (1024L * 1024L)
    val availableRamMb = memInfo.availMem / (1024L * 1024L)

    val statFs = StatFs(Environment.getDataDirectory().path)
    val totalStorageGb = (statFs.totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)).toFloat()
    val freeStorageGb = (statFs.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)).toFloat()

    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging =
      status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    val abis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "arm64-v8a" }

    return DeviceTelemetry(
      modelName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
      hardwareName = Build.HARDWARE.ifBlank { "mt6762" },
      abiSummary = abis,
      androidVersion = "Android ${Build.VERSION.RELEASE}",
      totalRamMb = totalRamMb,
      availableRamMb = availableRamMb,
      isLowRamState = memInfo.lowMemory || totalRamMb <= 3500L,
      freeStorageGb = freeStorageGb,
      totalStorageGb = totalStorageGb,
      batteryPercent = batteryPct,
      isCharging = isCharging,
      isDefaultLauncher = isAppDefaultLauncher(),
      isTermuxInstalled = isPackageInstalled("com.termux"),
    )
  }

  fun isAppDefaultLauncher(): Boolean {
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolveInfo =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.resolveActivity(
          homeIntent,
          PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
      }
    return resolveInfo?.activityInfo?.packageName == context.packageName
  }

  fun isPackageInstalled(packageName: String): Boolean =
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
          packageName,
          PackageManager.PackageInfoFlags.of(0),
        )
      } else {
        @Suppress("DEPRECATION") context.packageManager.getPackageInfo(packageName, 0)
      }
      true
    } catch (_: Exception) {
      false
    }

  suspend fun queryLaunchableApps(): List<InstalledAppInfo> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      val resolveList =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.queryIntentActivities(
            intent,
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
          )
        } else {
          @Suppress("DEPRECATION") pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }

      resolveList
        .asSequence()
        .filter { it.activityInfo.packageName != context.packageName }
        .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
        .map { resolveInfo ->
          val pkg = resolveInfo.activityInfo.packageName
          val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
          val isSystem =
            (resolveInfo.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
          val icon =
            runCatching { drawableToScaledBitmap(resolveInfo.loadIcon(pm), 72).asImageBitmap() }
              .getOrNull()
          InstalledAppInfo(
            label = label,
            packageName = pkg,
            activityName = resolveInfo.activityInfo.name,
            iconImageBitmap = icon,
            isSystemApp = isSystem,
            categoryHint = classifyPackage(pkg, label, isSystem),
          )
        }
        .sortedBy { it.label.lowercase() }
        .toList()
    }

  suspend fun scanLocalVncPorts(ports: IntRange = 5900..5905): List<Int> =
    withContext(Dispatchers.IO) {
      ports.filter { port ->
        runCatching {
          Socket().use { socket ->
            socket.connect(InetSocketAddress("127.0.0.1", port), 160)
            true
          }
        }.getOrDefault(false)
      }
    }

  suspend fun runShellDiagnostic(command: String): String =
    withContext(Dispatchers.IO) {
      runCatching {
        val process =
          ProcessBuilder("/system/bin/sh", "-c", command)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()
        output.trim().ifEmpty { "(no output)" }
      }.getOrElse { err -> "Shell error: ${err.message ?: "unknown"}" }
    }

  suspend fun detectLinuxApps(
    installOptions: LinuxInstallOptions,
    activeVncPorts: List<Int>,
    isVncConnected: Boolean,
    connectedDesktopName: String?,
  ): List<DetectedLinuxApp> =
    withContext(Dispatchers.IO) {
      val termuxPresent = isPackageInstalled("com.termux")
      val markerFile = File("/sdcard/DualBootOS/installed_apps.list")
      val markerApps =
        runCatching {
          if (markerFile.exists() && markerFile.canRead()) {
            markerFile.readLines().map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
          } else {
            emptySet()
          }
        }.getOrDefault(emptySet())

      val envLabel =
        when {
          isVncConnected && !connectedDesktopName.isNullOrBlank() -> connectedDesktopName
          activeVncPorts.isNotEmpty() -> "VNC :${activeVncPorts.first()}"
          installOptions.useDebianForBlender -> "Debian aarch64"
          else -> "Alpine aarch64"
        }

      LinuxDistroGuide.quickLaunchApps.map { preset ->
        val selectedInSuite =
          when (preset.id) {
            "blender" -> installOptions.includeBlender
            "gimp" -> installOptions.includeGimp
            "libreoffice" -> installOptions.includeLibreOffice
            "chromium" -> installOptions.includeChromium
            else -> true
          }
        val detectedByMarker = markerApps.contains(preset.id.lowercase())
        val status =
          when {
            isVncConnected && (detectedByMarker || selectedInSuite) -> LinuxAppStatus.LIVE_IN_VNC
            activeVncPorts.isNotEmpty() && (detectedByMarker || selectedInSuite) ->
              LinuxAppStatus.VNC_STANDBY
            (termuxPresent && selectedInSuite) || detectedByMarker ->
              LinuxAppStatus.INSTALLED_LOCAL
            else -> LinuxAppStatus.NOT_INSTALLED
          }
        DetectedLinuxApp(
          id = preset.id,
          name = preset.name,
          summary = preset.summary,
          launchCommand = preset.launchCommand,
          ramHint = preset.ramHint,
          status = status,
          environmentLabel = envLabel,
        )
      }
    }

  private fun classifyPackage(pkg: String, label: String, isSystem: Boolean): AppCategoryHint {
    val text = "${pkg.lowercase()} ${label.lowercase()}"
    return when {
      text.contains("chrome") ||
        text.contains("chromium") ||
        text.contains("browser") ||
        text.contains("firefox") ||
        text.contains("termux") ||
        text.contains("vnc") ||
        text.contains("terminal") -> AppCategoryHint.BROWSER_TOOLS
      text.contains("dialer") ||
        text.contains("phone") ||
        text.contains("mms") ||
        text.contains("message") ||
        text.contains("whatsapp") ||
        text.contains("telegram") ||
        text.contains("mail") -> AppCategoryHint.COMMUNICATION
      isSystem || text.contains("settings") -> AppCategoryHint.SYSTEM
      else -> AppCategoryHint.OTHER
    }
  }

  private fun drawableToScaledBitmap(drawable: Drawable, targetPx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      return Bitmap.createScaledBitmap(drawable.bitmap, targetPx, targetPx, true)
    }
    val bitmap = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, targetPx, targetPx)
    drawable.draw(canvas)
    return bitmap
  }
}
