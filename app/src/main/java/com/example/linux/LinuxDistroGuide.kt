package com.example.linux

data class DistroComparisonItem(
  val id: String,
  val name: String,
  val baseRamMb: String,
  val diskSize: String,
  val suitability: String,
  val recommended: Boolean,
  val supportsNativeBlender: Boolean,
  val notes: String,
)

data class LinuxAppPreset(
  val id: String,
  val name: String,
  val summary: String,
  val launchCommand: String,
  val ramHint: String,
)

data class ArchSection(
  val title: String,
  val subtitle: String,
  val bullets: List<String>,
)

data class LinuxInstallOptions(
  val useDebianForBlender: Boolean = true,
  val includeBlender: Boolean = true,
  val includeGimp: Boolean = true,
  val includeLibreOffice: Boolean = true,
  val includeChromium: Boolean = true,
  val includeDevAndMedia: Boolean = true,
)

object LinuxDistroGuide {

  val distroRecommendations: List<DistroComparisonItem> =
    listOf(
      DistroComparisonItem(
        id = "alpine",
        name = "Alpine Linux (aarch64) + Openbox",
        baseRamMb = "~90–120 MB idle",
        diskSize = "~550 MB w/ GIMP + LibreOffice + Chromium",
        suitability = "Fastest RAM efficiency (Vivo Y21A 3GB)",
        recommended = true,
        supportsNativeBlender = false,
        notes =
          "musl libc & BusyBox. Ideal for Chromium, GIMP, LibreOffice, and coding with ~1.9 GB free RAM.",
      ),
      DistroComparisonItem(
        id = "debian",
        name = "Debian Bookworm (aarch64) + Openbox",
        baseRamMb = "~185–220 MB idle",
        diskSize = "~2.4 GB w/ Blender + GIMP + LibreOffice",
        suitability = "Best for Real Blender + Full Creator Suite",
        recommended = false,
        supportsNativeBlender = true,
        notes =
          "glibc ARM64 packages include native Blender, GIMP, LibreOffice, and VirGL Mesa OpenGL 3.3 support.",
      ),
      DistroComparisonItem(
        id = "void",
        name = "Void Linux (aarch64-musl) + JWM",
        baseRamMb = "~130 MB idle",
        diskSize = "~750 MB",
        suitability = "Lightweight rolling alternative",
        recommended = false,
        supportsNativeBlender = false,
        notes =
          "Fast runit init and low memory footprint, great for lightweight desktop tools and terminal workflows.",
      ),
    )

  val quickLaunchApps: List<LinuxAppPreset> =
    listOf(
      LinuxAppPreset(
        id = "blender",
        name = "Blender (Smooth 3GB)",
        summary = "4-thread Workbench OpenGL 3.3 VirGL/Mesa profile",
        launchCommand = "DISPLAY=:1 /usr/local/bin/start-blender-smooth &",
        ramHint = "~550–900 MB",
      ),
      LinuxAppPreset(
        id = "gimp",
        name = "GIMP Studio",
        summary = "256 MB tile cache limit, no-splash fast boot",
        launchCommand = "DISPLAY=:1 gimp --no-splash &",
        ramHint = "~220–380 MB",
      ),
      LinuxAppPreset(
        id = "libreoffice",
        name = "LibreOffice Writer",
        summary = "GTK3 VCL hardware-light office suite",
        launchCommand = "DISPLAY=:1 SAL_USE_VCLPLUGIN=gtk3 libreoffice --writer &",
        ramHint = "~240 MB",
      ),
      LinuxAppPreset(
        id = "chromium",
        name = "Chromium (GLES)",
        summary = "ANGLE GLES + 2-renderer cap for 3GB RAM",
        launchCommand = "DISPLAY=:1 /usr/local/bin/start-chromium-smooth &",
        ramHint = "~420 MB",
      ),
      LinuxAppPreset(
        id = "thunar",
        name = "Files (Thunar)",
        summary = "Lightweight Linux file manager",
        launchCommand = "DISPLAY=:1 thunar &",
        ramHint = "~35 MB",
      ),
      LinuxAppPreset(
        id = "terminal",
        name = "Linux Terminal",
        summary = "Lightweight xfce4-terminal / xterm",
        launchCommand = "DISPLAY=:1 xfce4-terminal &",
        ramHint = "~25 MB",
      ),
    )

  fun buildInstallScript(options: LinuxInstallOptions): String {
    val useDebian = options.useDebianForBlender || options.includeBlender
    return if (useDebian) {
      buildDebianCreatorScript(options)
    } else {
      buildAlpineLiteScript(options)
    }
  }

  private fun buildDebianCreatorScript(options: LinuxInstallOptions): String {
    val packages =
      buildList {
        add("openbox")
        add("tigervnc-standalone-server")
        add("dbus-x11")
        add("thunar")
        add("mousepad")
        add("xfce4-terminal")
        add("fonts-dejavu-core")
        add("libgl1-mesa-dri")
        add("mesa-utils")
        if (options.includeBlender) add("blender")
        if (options.includeGimp) add("gimp")
        if (options.includeLibreOffice) {
          add("libreoffice-writer")
          add("libreoffice-calc")
          add("libreoffice-impress")
          add("libreoffice-gtk3")
        }
        if (options.includeChromium) add("chromium")
        if (options.includeDevAndMedia) {
          add("vlc")
          add("htop")
          add("git")
          add("python3")
          add("xclip")
        }
      }.joinToString(" ")

    return """
      |#!/data/data/com.termux/files/usr/bin/bash
      |# Real Debian Bookworm ARM64 + VirGL + Blender/GIMP/LibreOffice/Chromium (Vivo Y21A 3GB RAM)
      |pkg update -y && pkg install -y proot-distro pulseaudio virglrenderer-android
      |proot-distro install debian 2>/dev/null || true
      |proot-distro login debian -- bash -c '
      |  apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y $packages
      |  mkdir -p ~/.vnc ~/.config/openbox ~/chromium-safe-profile
      |  cat << "EOF" > ~/.vnc/xstartup
      |#!/bin/sh
      |unset SESSION_MANAGER
      |unset DBUS_SESSION_BUS_ADDRESS
      |export XDG_RUNTIME_DIR=/tmp/runtime-root
      |mkdir -p "${'$'}XDG_RUNTIME_DIR" && chmod 700 "${'$'}XDG_RUNTIME_DIR"
      |dbus-launch --exit-with-session openbox-session &
      |EOF
      |  chmod +x ~/.vnc/xstartup
      |  cat << "EOF" > /usr/local/bin/start-blender-smooth
      |#!/bin/sh
      |export MESA_GL_VERSION_OVERRIDE=3.3
      |export MESA_GLSL_VERSION_OVERRIDE=330
      |if [ -S /tmp/.virgl_test ]; then
      |  export GALLIUM_DRIVER=virpipe
      |else
      |  export LIBGL_ALWAYS_SOFTWARE=1
      |fi
      |exec blender -t 4 --factory-startup "${'$'}@"
      |EOF
      |  chmod +x /usr/local/bin/start-blender-smooth
      |  cat << "EOF" > /usr/local/bin/start-chromium-smooth
      |#!/bin/sh
      |exec chromium \
      |  --no-sandbox \
      |  --disable-dev-shm-usage \
      |  --enable-gpu-rasterization \
      |  --ignore-gpu-blocklist \
      |  --use-gl=angle \
      |  --use-angle=gles \
      |  --enable-zero-copy \
      |  --renderer-process-limit=2 \
      |  --user-data-dir="${'$'}HOME/chromium-safe-profile" "${'$'}@"
      |EOF
      |  chmod +x /usr/local/bin/start-chromium-smooth
      |  cat << "EOF" > ~/.config/openbox/menu.xml
      |<?xml version="1.0" encoding="UTF-8"?>
      |<openbox_menu xmlns="http://openbox.org/3.4/menu">
      |  <menu id="root-menu" label="DualBoot Linux">
      |    <item label="Terminal"><action name="Execute"><command>xfce4-terminal</command></action></item>
      |    <item label="Files (Thunar)"><action name="Execute"><command>thunar</command></action></item>
      |    <item label="Blender (Smooth 3GB)"><action name="Execute"><command>/usr/local/bin/start-blender-smooth</command></action></item>
      |    <item label="GIMP"><action name="Execute"><command>gimp --no-splash</command></action></item>
      |    <item label="LibreOffice Writer"><action name="Execute"><command>libreoffice --writer</command></action></item>
      |    <item label="Chromium (GLES)"><action name="Execute"><command>/usr/local/bin/start-chromium-smooth</command></action></item>
      |  </menu>
      |</openbox_menu>
      |EOF
      |'
      |mkdir -p /sdcard/DualBootOS 2>/dev/null || true
      |printf "terminal\nthunar\n${if (options.includeBlender) "blender\n" else ""}${if (options.includeGimp) "gimp\n" else ""}${if (options.includeLibreOffice) "libreoffice\n" else ""}${if (options.includeChromium) "chromium\n" else ""}" > /sdcard/DualBootOS/installed_apps.list 2>/dev/null || true
      |# Start VirGL GPU bridge + non-interactive TigerVNC (:1 @ 1280x720 16-bit smooth mode)
      |pkill -f virgl_test_server_android 2>/dev/null || true
      |virgl_test_server_android --no-egl &
      |proot-distro login debian --shared-tmp -- bash -c 'vncserver -kill :1 2>/dev/null || true; vncserver :1 -geometry 1280x720 -depth 16 -localhost yes -SecurityTypes None'
    """.trimMargin()
  }

  private fun buildAlpineLiteScript(options: LinuxInstallOptions): String {
    val packages =
      buildList {
        add("openbox")
        add("tigervnc")
        add("dbus")
        add("thunar")
        add("mousepad")
        add("xfce4-terminal")
        add("ttf-dejavu")
        add("mesa-dri-gallium")
        add("mesa-egl")
        if (options.includeGimp) add("gimp")
        if (options.includeLibreOffice) add("libreoffice")
        if (options.includeChromium) add("chromium")
        if (options.includeDevAndMedia) {
          add("vlc")
          add("htop")
          add("git")
          add("python3")
          add("xclip")
        }
      }.joinToString(" ")

    return """
      |#!/data/data/com.termux/files/usr/bin/bash
      |# Ultra-Light Alpine Linux ARM64 + Openbox + TigerVNC (Vivo Y21A 3GB RAM)
      |pkg update -y && pkg install -y proot-distro pulseaudio
      |proot-distro install alpine 2>/dev/null || true
      |proot-distro login alpine -- sh -c '
      |  apk update && apk upgrade
      |  apk add --no-cache $packages
      |  mkdir -p ~/.vnc ~/.config/openbox ~/chromium-safe-profile
      |  cat << "EOF" > ~/.vnc/xstartup
      |#!/bin/sh
      |unset SESSION_MANAGER
      |unset DBUS_SESSION_BUS_ADDRESS
      |export XDG_RUNTIME_DIR=/tmp/runtime-root
      |mkdir -p "${'$'}XDG_RUNTIME_DIR" && chmod 700 "${'$'}XDG_RUNTIME_DIR"
      |dbus-launch --exit-with-session openbox-session &
      |EOF
      |  chmod +x ~/.vnc/xstartup
      |  cat << "EOF" > /usr/local/bin/start-chromium-smooth
      |#!/bin/sh
      |exec chromium \
      |  --no-sandbox \
      |  --disable-dev-shm-usage \
      |  --enable-gpu-rasterization \
      |  --ignore-gpu-blocklist \
      |  --use-gl=angle \
      |  --use-angle=gles \
      |  --enable-zero-copy \
      |  --renderer-process-limit=2 \
      |  --user-data-dir="${'$'}HOME/chromium-safe-profile" "${'$'}@"
      |EOF
      |  chmod +x /usr/local/bin/start-chromium-smooth
      |  cat << "EOF" > ~/.config/openbox/menu.xml
      |<?xml version="1.0" encoding="UTF-8"?>
      |<openbox_menu xmlns="http://openbox.org/3.4/menu">
      |  <menu id="root-menu" label="Alpine Linux">
      |    <item label="Terminal"><action name="Execute"><command>xfce4-terminal</command></action></item>
      |    <item label="Files (Thunar)"><action name="Execute"><command>thunar</command></action></item>
      |    <item label="GIMP"><action name="Execute"><command>gimp --no-splash</command></action></item>
      |    <item label="LibreOffice"><action name="Execute"><command>libreoffice</command></action></item>
      |    <item label="Chromium (GLES)"><action name="Execute"><command>/usr/local/bin/start-chromium-smooth</command></action></item>
      |  </menu>
      |</openbox_menu>
      |EOF
      |'
      |mkdir -p /sdcard/DualBootOS 2>/dev/null || true
      |printf "terminal\nthunar\n${if (options.includeGimp) "gimp\n" else ""}${if (options.includeLibreOffice) "libreoffice\n" else ""}${if (options.includeChromium) "chromium\n" else ""}" > /sdcard/DualBootOS/installed_apps.list 2>/dev/null || true
      |proot-distro login alpine -- sh -c 'vncserver -kill :1 2>/dev/null || true; vncserver :1 -geometry 1280x720 -depth 16 -localhost yes -SecurityTypes None'
    """.trimMargin()
  }

  val chromiumStartCommand: String =
    "DISPLAY=:1 /usr/local/bin/start-chromium-smooth --force-https-upgrades https://duckduckgo.com &"

  val safeLoginChecklist: List<String> =
    listOf(
      "Use Native Android Browser for Google, banking, or OAuth logins (uses hardware Play Integrity & Android Keystore).",
      "In Linux PRoot, --no-sandbox disables kernel user-namespace isolation; use dedicated --user-data-dir=~/chromium-safe-profile.",
      "Bind TigerVNC strictly to localhost (-localhost yes) so only DualBoot OS on 127.0.0.1:5901 reaches your desktop.",
      "For Blender on Vivo Y21A (PowerVR GE8320 / 3GB RAM): keep shading on Solid/Workbench, cap threads (-t 4), and avoid Cycles CPU rendering.",
    )

  val vivoY21aArchitectureSections: List<ArchSection> =
    listOf(
      ArchSection(
        title = "1. Hardware Bootloader vs Userspace Dual-Boot (Vivo Y21A)",
        subtitle = "MediaTek Helio P22 (MT6762) · ARMv8-A 64-bit · 3 GB LPDDR4X",
        bullets =
          listOf(
            "Hardware Boot Chain: MT6762 BootROM -> Preloader -> Little Kernel (LK) -> boot_a / boot_b (Linux Kernel + Ramdisk) -> Android /system & /userdata.",
            "True Partition Dual-Boot Requirements: Requires unlocked bootloader, repartitioning /userdata (or creating a dedicated 'linux_root' ext4 image), and a custom LK/initramfs menu reading Volume keys over /dev/fb0.",
            "Zero-Root Userspace Dual-Boot: Retail Vivo devices lock fastboot and enforce AVB 2.0. DualBoot OS provides instant dual-boot switching using CATEGORY_HOME + PRoot Alpine/Debian + VirGL OpenGL + native RFB VNC.",
          ),
      ),
      ArchSection(
        title = "2. 3 GB RAM Budget for Blender, GIMP, LibreOffice & Chromium",
        subtitle = "Keeping smooth frame rates without Android LMKD kills",
        bullets =
          listOf(
            "Android System + DualBoot OS (16-bit RGB565 VNC): ~1.20 GB resident.",
            "Openbox + TigerVNC (:1 @ 1280x720x16): ~110 MB resident.",
            "VirGL (`virgl_test_server_android`) + MESA_GL_VERSION_OVERRIDE=3.3: enables Blender 3D viewport acceleration.",
            "Run one heavy suite at a time (Blender ~700 MB OR GIMP/LibreOffice ~300 MB OR Chromium ~450 MB) for smooth zero-stutter performance.",
          ),
      ),
      ArchSection(
        title = "3. Built-in RFB 3.8 VNC & Desktop App Bridge",
        subtitle = "Zero-copy local TCP socket rendering & 1-tap app launching",
        bullets =
          listOf(
            "Transport: Direct TCP loopback (127.0.0.1:5901) with TCP_NODELAY and 16-bit RGB565 SetPixelFormat.",
            "Security: Supports RFB Security Type 1 (localhost) and Type 2 (VncAuth bit-reversed DES challenge-response).",
            "Desktop Integration: Openbox root menu + live VNC Quick-Launch Apps drawer starts Blender, GIMP, LibreOffice, Chromium, and Thunar with 1 tap.",
          ),
      ),
    )
}
