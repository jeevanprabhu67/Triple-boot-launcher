package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberTelemetry
import com.example.ui.theme.CyanLinux
import com.example.ui.theme.CyanLinuxContainer
import com.example.ui.theme.EmeraldAndroid
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary

data class DesktopKeyEvent(
  val x11KeySym: Int,
  val text: String?,
  val ctrl: Boolean,
  val alt: Boolean,
  val shift: Boolean,
)

@Composable
fun OnScreenDesktopKeyboard(
  onKeyEvent: (DesktopKeyEvent) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var ctrlActive by remember { mutableStateOf(false) }
  var altActive by remember { mutableStateOf(false) }
  var shiftActive by remember { mutableStateOf(false) }

  fun emitKey(keySym: Int, text: String?, consumeModifiers: Boolean = true) {
    val resolvedText =
      if (text != null && shiftActive && text.length == 1 && text[0].isLetter()) {
        text.uppercase()
      } else {
        text
      }
    val resolvedSym =
      if (resolvedText != null && resolvedText.length == 1 && resolvedText[0].code in 0x20..0x7E) {
        resolvedText[0].code
      } else {
        keySym
      }
    onKeyEvent(
      DesktopKeyEvent(
        x11KeySym = resolvedSym,
        text = resolvedText,
        ctrl = ctrlActive,
        alt = altActive,
        shift = shiftActive,
      )
    )
    if (consumeModifiers) {
      ctrlActive = false
      altActive = false
      shiftActive = false
    }
  }

  Surface(
    color = SlateSurface.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, SlateBorder),
    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
    modifier = modifier.fillMaxWidth().navigationBarsPadding().testTag("onscreen_desktop_keyboard"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      // Control & Navigation Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        KeyButton("Esc", weight = 1f) { emitKey(0xFF1B, null) }
        KeyButton("Tab", weight = 1f) { emitKey(0xFF09, "\t") }
        KeyButton("Ctrl", active = ctrlActive, weight = 1f) { ctrlActive = !ctrlActive }
        KeyButton("Alt", active = altActive, weight = 1f) { altActive = !altActive }
        KeyButton("Sup", weight = 1f) { emitKey(0xFFEB, null) }
        KeyButton("←", weight = 0.85f) { emitKey(0xFF51, null) }
        KeyButton("↓", weight = 0.85f) { emitKey(0xFF54, null) }
        KeyButton("↑", weight = 0.85f) { emitKey(0xFF52, null) }
        KeyButton("→", weight = 0.85f) { emitKey(0xFF53, null) }
        KeyButton("Hide", accent = AmberTelemetry, weight = 1.1f) { onClose() }
      }

      // Number / Symbol Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "/").forEach { k ->
          KeyButton(k, weight = 1f) { emitKey(k[0].code, k) }
        }
      }

      // QWERTY Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").forEach { k ->
          val label = if (shiftActive) k.uppercase() else k
          KeyButton(label, weight = 1f) { emitKey(k[0].code, k) }
        }
      }

      // ASDF Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", ":").forEach { k ->
          val label = if (shiftActive && k[0].isLetter()) k.uppercase() else k
          KeyButton(label, weight = 1f) { emitKey(k[0].code, k) }
        }
      }

      // ZXCV Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        KeyButton("⇧", active = shiftActive, weight = 1.3f) { shiftActive = !shiftActive }
        listOf("z", "x", "c", "v", "b", "n", "m", ".").forEach { k ->
          val label = if (shiftActive && k[0].isLetter()) k.uppercase() else k
          KeyButton(label, weight = 1f) { emitKey(k[0].code, k) }
        }
        KeyButton("⌫", accent = CyanLinux, weight = 1.4f) { emitKey(0xFF08, "\b") }
      }

      // Bottom Space & Enter Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        KeyButton("~", weight = 1f) { emitKey('~'.code, "~") }
        KeyButton("&", weight = 1f) { emitKey('&'.code, "&") }
        KeyButton("Space", weight = 4.6f) { emitKey(0x0020, " ") }
        KeyButton("=", weight = 1f) { emitKey('='.code, "=") }
        KeyButton("Enter", accent = EmeraldAndroid, weight = 2f) { emitKey(0xFF0D, "\n") }
      }
    }
  }
}

@Composable
private fun RowScope.KeyButton(
  label: String,
  weight: Float,
  active: Boolean = false,
  accent: Color? = null,
  onClick: () -> Unit,
) {
  val bg =
    when {
      active -> CyanLinuxContainer
      accent != null -> accent.copy(alpha = 0.20f)
      else -> SlateElevated
    }
  val fg =
    when {
      active -> CyanLinux
      accent != null -> accent
      else -> TextPrimary
    }
  val border =
    when {
      active -> CyanLinux
      accent != null -> accent.copy(alpha = 0.55f)
      else -> SlateBorder
    }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.weight(weight)
        .height(36.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(bg)
        .clickable(onClick = onClick)
        .padding(horizontal = 2.dp),
  ) {
    Surface(
      color = Color.Transparent,
      border = BorderStroke(0.75.dp, border),
      shape = RoundedCornerShape(8.dp),
      modifier = Modifier.matchParentSize(),
    ) {}
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Medium,
      color = fg,
      maxLines = 1,
    )
  }
}
