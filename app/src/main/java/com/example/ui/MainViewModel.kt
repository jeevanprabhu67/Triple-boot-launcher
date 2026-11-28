package com.example.ui

import android.app.ActivityOptions
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppCategoryHint
import com.example.data.BootPreferences
import com.example.data.BootPreferencesRepository
import com.example.data.DetectedLinuxApp
import com.example.data.DeviceTelemetry
import com.example.data.InstalledAppInfo
import com.example.data.LinuxAppStatus
import com.example.data.VncProfile
import com.example.linux.LinuxDistroGuide
import com.example.linux.LinuxInstallOptions
import com.example.system.DeviceTelemetryManager
import com.example.vnc.VncClient
import com.example.vnc.VncConnectionState
import com.example.vnc.VncFrameState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class LauncherFilter {
  ALL,
  USER_APPS,
  BROWSERS_TOOLS,
  COMMUNICATION,
  SYSTEM,
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = BootPreferencesRepository(application)
  private val telemetryManager = DeviceTelemetryManager(application)
  val vncClient = VncClient(viewModelScope)

  val preferences: StateFlow<BootPreferences> =
    prefsRepo.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = BootPreferences(),
    )

  private val _telemetry = MutableStateFlow(telemetryManager.readTelemetry())
  val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

  private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

  private val _appsLoading = MutableStateFlow(true)
  val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

  private val _activeLocalVncPorts = MutableStateFlow<List<Int>>(emptyList())
  val activeLocalVncPorts: StateFlow<List<Int>> = _activeLocalVncPorts.asStateFlow()

  private val _shellOutput =
    MutableStateFlow("Tap a quick diagnostic below or enter a shell command.")
  val shellOutput: StateFlow<String> = _shellOutput.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _installOptions = MutableStateFlow(LinuxInstallOptions())
  val installOptions: StateFlow<LinuxInstallOptions> = _installOptions.asStateFlow()

  private val _watchingForVnc = MutableStateFlow(false)
  val watchingForVnc: StateFlow<Boolean> = _watchingForVnc.asStateFlow()

  private val _detectedLinuxApps = MutableStateFlow<List<DetectedLinuxApp>>(emptyList())
  val detectedLinuxApps: StateFlow<List<DetectedLinuxApp>> = _detectedLinuxApps.asStateFlow()

  private var watchJob: Job? = null

  val vncConnectionState: StateFlow<VncConnectionState> = vncClient.connectionState
  val vncFrameState: StateFlow<VncFrameState> = vncClient.frameState

  init {
    refreshAll()
    viewModelScope.launch {
      vncClient.connectionState.collect { refreshLinuxAppDetection() }
    }
  }

  fun refreshAll() {
    _telemetry.value = telemetryManager.readTelemetry()
    viewModelScope.launch {
      _appsLoading.value = true
      _installedApps.value = telemetryManager.queryLaunchableApps()
      _appsLoading.value = false
    }
    scanLocalVncPorts()
  }

  fun refreshTelemetryOnly() {
    _telemetry.value = telemetryManager.readTelemetry()
  }

  fun scanLocalVncPorts() {
    viewModelScope.launch {
      _activeLocalVncPorts.value = telemetryManager.scanLocalVncPorts()
      refreshLinuxAppDetection()
    }
  }

  fun refreshLinuxAppDetection() {
    viewModelScope.launch {
      val connState = vncClient.connectionState.value
      val connectedName = (connState as? VncConnectionState.Connected)?.desktopName
      _detectedLinuxApps.value =
        telemetryManager.detectLinuxApps(
          installOptions = _installOptions.value,
          activeVncPorts = _activeLocalVncPorts.value,
          isVncConnected = connState is VncConnectionState.Connected,
          connectedDesktopName = connectedName,
        )
    }
  }

  fun setAskOnBoot(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAskOnBoot(enabled) }
  }

  fun setLowRamSmoothMode(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setLowRamSmoothMode(enabled) }
  }

  fun togglePinApp(packageName: String) {
    viewModelScope.launch { prefsRepo.togglePinnedPackage(packageName) }
  }

  fun selectVncProfile(profileId: String) {
    viewModelScope.launch { prefsRepo.selectVncProfile(profileId) }
  }

  fun saveVncProfile(profile: VncProfile) {
    viewModelScope.launch { prefsRepo.saveVncProfile(profile) }
  }

  fun deleteVncProfile(profileId: String) {
    viewModelScope.launch { prefsRepo.deleteVncProfile(profileId) }
  }

  fun connectVnc(profile: VncProfile) {
    val use16Bit = profile.lowRam16Bit || preferences.value.lowRamSmoothMode
    vncClient.connect(
      host = profile.host.trim(),
      port = profile.port,
      password = profile.password,
      lowRam16Bit = use16Bit,
    )
  }

  fun disconnectVnc() {
    vncClient.disconnect()
  }

  fun launchApp(packageName: String, activityName: String? = null): Boolean {
    val ctx = getApplication<Application>()
    val componentIntent =
      if (!activityName.isNullOrBlank()) {
        Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_LAUNCHER)
          setClassName(packageName, activityName)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
      } else {
        null
      }
    val launchIntent = componentIntent ?: ctx.packageManager.getLaunchIntentForPackage(packageName)
    return if (launchIntent != null) {
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching {
        ctx.startActivity(launchIntent)
        true
      }.getOrElse {
        val fallback = ctx.packageManager.getLaunchIntentForPackage(packageName)
        if (fallback != null) {
          fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          runCatching {
            ctx.startActivity(fallback)
            true
          }.getOrDefault(false)
        } else {
          false
        }
      }
    } else {
      _statusBanner.value = "No launchable activity found for $packageName"
      false
    }
  }

  fun launchAppInFreeformBounds(
    packageName: String,
    activityName: String? = null,
    bounds: Rect? = null,
  ) {
    val ctx = getApplication<Application>()
    val intent =
      if (!activityName.isNullOrBlank()) {
        Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_LAUNCHER)
          setClassName(packageName, activityName)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }
      } else {
        ctx.packageManager.getLaunchIntentForPackage(packageName)?.apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }
      }

    if (intent == null) {
      _statusBanner.value = "Cannot launch $packageName"
      return
    }

    val optionsBundle =
      if (bounds != null) {
        ActivityOptions.makeBasic().setLaunchBounds(bounds).toBundle()
      } else {
        null
      }

    runCatching {
      if (optionsBundle != null) {
        ctx.startActivity(intent, optionsBundle)
      } else {
        ctx.startActivity(intent)
      }
    }.onFailure {
      launchApp(packageName, activityName)
    }
  }

  fun openAppDetails(packageName: String) {
    val ctx = getApplication<Application>()
    val intent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { ctx.startActivity(intent) }
  }

  fun openDefaultHomeSettings() {
    val ctx = getApplication<Application>()
    val homeSettings =
      Intent(Settings.ACTION_HOME_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    val fallback =
      Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { ctx.startActivity(homeSettings) }
      .onFailure { runCatching { ctx.startActivity(fallback) } }
  }

  fun openTermuxOrInstallPage() {
    val ctx = getApplication<Application>()
    if (telemetryManager.isPackageInstalled("com.termux")) {
      launchApp("com.termux")
    } else {
      openSafeBrowserUrl("https://f-droid.org/packages/com.termux/")
    }
  }

  fun openSafeBrowserUrl(url: String) {
    val ctx = getApplication<Application>()
    val intent =
      Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { ctx.startActivity(intent) }.onFailure {
      _statusBanner.value = "Could not open browser for $url"
    }
  }

  fun copyToClipboard(label: String, text: String) {
    val ctx = getApplication<Application>()
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    _statusBanner.value = "Copied $label to clipboard"
  }

  fun runShellCommand(command: String) {
    if (command.isBlank()) return
    viewModelScope.launch {
      _shellOutput.value = "$ $command\nRunning..."
      val out = telemetryManager.runShellDiagnostic(command.trim())
      _shellOutput.value = "$ $command\n$out"
    }
  }

  fun clearBanner() {
    _statusBanner.value = null
  }

  fun updateInstallOptions(transform: (LinuxInstallOptions) -> LinuxInstallOptions) {
    _installOptions.value = transform(_installOptions.value)
  }

  fun startLinuxInstallInTermux() {
    val script = LinuxDistroGuide.buildInstallScript(_installOptions.value)
    copyToClipboard("Linux Install Script", script)
    startWatchingForVncAndAutoConnect()
    openTermuxOrInstallPage()
  }

  fun startWatchingForVncAndAutoConnect() {
    watchJob?.cancel()
    _watchingForVnc.value = true
    watchJob =
      viewModelScope.launch {
        while (isActive) {
          val ports = telemetryManager.scanLocalVncPorts()
          _activeLocalVncPorts.value = ports
          if (ports.isNotEmpty()) {
            _watchingForVnc.value = false
            val targetPort = ports.first()
            val profile =
              preferences.value.vncProfiles.firstOrNull { it.port == targetPort }
                ?: VncProfile(
                  id = "auto_$targetPort",
                  name = "Linux Desktop (:$targetPort)",
                  host = "127.0.0.1",
                  port = targetPort,
                  lowRam16Bit = preferences.value.lowRamSmoothMode,
                )
            connectVnc(profile)
            _statusBanner.value = "Detected Linux VNC on :$targetPort — connecting!"
            break
          }
          delay(2000L)
        }
      }
  }

  fun stopWatchingForVnc() {
    watchJob?.cancel()
    _watchingForVnc.value = false
  }

  fun launchLinuxAppInVnc(launchCommand: String) {
    viewModelScope.launch {
      // Open terminal via Ctrl+Alt+T, wait briefly, then run command
      vncClient.sendKeyPress('t'.code, ctrl = true, alt = true)
      delay(450L)
      vncClient.sendText("$launchCommand\n")
    }
  }

  fun quickLaunchLinuxAppFromAndroid(
    app: DetectedLinuxApp,
    onOpenVncViewer: () -> Unit,
    onOpenLinuxInstaller: () -> Unit,
  ) {
    when (app.status) {
      LinuxAppStatus.LIVE_IN_VNC -> {
        onOpenVncViewer()
        launchLinuxAppInVnc(app.launchCommand)
        _statusBanner.value = "Launching ${app.name} in active VNC session"
      }
      LinuxAppStatus.VNC_STANDBY -> {
        val targetPort = _activeLocalVncPorts.value.firstOrNull() ?: 5901
        val profile =
          preferences.value.vncProfiles.firstOrNull { it.port == targetPort }
            ?: VncProfile(
              id = "quick_$targetPort",
              name = "Linux Desktop (:$targetPort)",
              host = "127.0.0.1",
              port = targetPort,
              lowRam16Bit = preferences.value.lowRamSmoothMode,
            )
        onOpenVncViewer()
        viewModelScope.launch {
          connectVnc(profile)
          var waitedMs = 0L
          while (waitedMs < 4500L && vncClient.connectionState.value !is VncConnectionState.Connected) {
            delay(200L)
            waitedMs += 200L
          }
          if (vncClient.connectionState.value is VncConnectionState.Connected) {
            launchLinuxAppInVnc(app.launchCommand)
            _statusBanner.value = "Connected VNC & launching ${app.name}"
          }
        }
      }
      LinuxAppStatus.INSTALLED_LOCAL -> {
        _statusBanner.value = "Start TigerVNC (:5901) in Termux or tap Auto-Connect to launch ${app.name}"
        onOpenLinuxInstaller()
      }
      LinuxAppStatus.NOT_INSTALLED -> {
        _statusBanner.value = "${app.name} is not enabled yet — install it in 1 tap"
        onOpenLinuxInstaller()
      }
    }
  }

  fun openSystemSettings(action: String = Settings.ACTION_SETTINGS) {
    val ctx = getApplication<Application>()
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(intent) }
      .onFailure {
        runCatching {
          ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
      }
  }

  fun pickDefaultDockApps(apps: List<InstalledAppInfo>): List<InstalledAppInfo> {
    val priorityKeywords =
      listOf("dialer", "phone", "messaging", "mms", "chrome", "chromium", "browser", "camera", "termux", "settings")
    val picked = mutableListOf<InstalledAppInfo>()
    for (kw in priorityKeywords) {
      val match =
        apps.firstOrNull { app ->
          !picked.contains(app) &&
            (app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw))
        }
      if (match != null) picked.add(match)
      if (picked.size >= 5) break
    }
    if (picked.size < 5) {
      apps.filterNot { picked.contains(it) }.take(5 - picked.size).forEach { picked.add(it) }
    }
    return picked
  }

  fun filterApps(
    apps: List<InstalledAppInfo>,
    query: String,
    filter: LauncherFilter,
  ): List<InstalledAppInfo> {
    val q = query.trim().lowercase()
    return apps.filter { app ->
      val matchesFilter =
        when (filter) {
          LauncherFilter.ALL -> true
          LauncherFilter.USER_APPS -> !app.isSystemApp
          LauncherFilter.BROWSERS_TOOLS -> app.categoryHint == AppCategoryHint.BROWSER_TOOLS
          LauncherFilter.COMMUNICATION -> app.categoryHint == AppCategoryHint.COMMUNICATION
          LauncherFilter.SYSTEM -> app.isSystemApp
        }
      val matchesQuery =
        q.isEmpty() ||
          app.label.lowercase().contains(q) ||
          app.packageName.lowercase().contains(q)
      matchesFilter && matchesQuery
    }
  }

  override fun onCleared() {
    super.onCleared()
    vncClient.disconnect()
  }
}
