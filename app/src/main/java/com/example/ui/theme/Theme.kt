package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DualBootColorScheme =
  darkColorScheme(
    primary = CyanLinux,
    onPrimary = ObsidianBg,
    primaryContainer = CyanLinuxContainer,
    onPrimaryContainer = CyanLinux,
    secondary = EmeraldAndroid,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldAndroidContainer,
    onSecondaryContainer = EmeraldAndroid,
    tertiary = AmberTelemetry,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = RoseError,
    onError = ObsidianBg,
  )

@Composable
fun DualBootTheme(content: @Composable () -> Unit) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
      }
    }
  }

  MaterialTheme(
    colorScheme = DualBootColorScheme,
    typography = DualBootTypography,
    content = content,
  )
}
