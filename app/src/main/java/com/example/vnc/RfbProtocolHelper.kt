package com.example.vnc

import android.view.KeyEvent
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.DESKeySpec

object RfbProtocolHelper {

  /**
   * Standard RFB VncAuth (Security Type 2) reverses the bit order of each of the 8 key bytes
   * before performing DES ECB encryption on the 16-byte server challenge.
   */
  fun reverseBitsPerByte(key: ByteArray): ByteArray {
    val out = ByteArray(8)
    for (i in 0 until 8) {
      val b = if (i < key.size) key[i].toInt() and 0xFF else 0
      var reversed = 0
      for (bit in 0 until 8) {
        if ((b and (1 shl bit)) != 0) {
          reversed = reversed or (1 shl (7 - bit))
        }
      }
      out[i] = reversed.toByte()
    }
    return out
  }

  fun encryptVncChallenge(challenge16: ByteArray, password: String): ByteArray {
    require(challenge16.size == 16) { "VNC challenge must be 16 bytes" }
    val rawKey = password.toByteArray(Charsets.ISO_8859_1)
    val reversedKey = reverseBitsPerByte(rawKey)
    val keySpec = DESKeySpec(reversedKey)
    val secretKey = SecretKeyFactory.getInstance("DES").generateSecret(keySpec)
    val cipher = Cipher.getInstance("DES/ECB/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, secretKey)
    return cipher.doFinal(challenge16)
  }

  fun androidKeyToX11KeySym(keyCode: Int, unicodeChar: Int): Int? {
    if (unicodeChar in 0x20..0x7E) {
      return unicodeChar
    }
    return when (keyCode) {
      KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> 0xFF0D
      KeyEvent.KEYCODE_DEL -> 0xFF08 // BackSpace
      KeyEvent.KEYCODE_FORWARD_DEL -> 0xFFFF
      KeyEvent.KEYCODE_TAB -> 0xFF09
      KeyEvent.KEYCODE_ESCAPE -> 0xFF1B
      KeyEvent.KEYCODE_SPACE -> 0x0020
      KeyEvent.KEYCODE_DPAD_UP -> 0xFF52
      KeyEvent.KEYCODE_DPAD_DOWN -> 0xFF54
      KeyEvent.KEYCODE_DPAD_LEFT -> 0xFF51
      KeyEvent.KEYCODE_DPAD_RIGHT -> 0xFF53
      KeyEvent.KEYCODE_MOVE_HOME -> 0xFF50
      KeyEvent.KEYCODE_MOVE_END -> 0xFF57
      KeyEvent.KEYCODE_PAGE_UP -> 0xFF55
      KeyEvent.KEYCODE_PAGE_DOWN -> 0xFF56
      KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> 0xFFE3
      KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> 0xFFE9
      KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> 0xFFE1
      KeyEvent.KEYCODE_META_LEFT, KeyEvent.KEYCODE_META_RIGHT -> 0xFFEB
      KeyEvent.KEYCODE_F1 -> 0xFFBE
      KeyEvent.KEYCODE_F2 -> 0xFFBF
      KeyEvent.KEYCODE_F3 -> 0xFFC0
      KeyEvent.KEYCODE_F4 -> 0xFFC1
      KeyEvent.KEYCODE_F5 -> 0xFFC2
      KeyEvent.KEYCODE_F6 -> 0xFFC3
      KeyEvent.KEYCODE_F7 -> 0xFFC4
      KeyEvent.KEYCODE_F8 -> 0xFFC5
      KeyEvent.KEYCODE_F9 -> 0xFFC6
      KeyEvent.KEYCODE_F10 -> 0xFFC7
      KeyEvent.KEYCODE_F11 -> 0xFFC8
      KeyEvent.KEYCODE_F12 -> 0xFFC9
      else -> null
    }
  }

  /**
   * Decodes RGB565 little-endian 2-byte pixel into ARGB8888 integer for Android Bitmap/IntArray.
   */
  fun rgb565ToArgb(lowByte: Int, highByte: Int): Int {
    val pixel = ((highByte and 0xFF) shl 8) or (lowByte and 0xFF)
    val r5 = (pixel ushr 11) and 0x1F
    val g6 = (pixel ushr 5) and 0x3F
    val b5 = pixel and 0x1F
    val r8 = (r5 shl 3) or (r5 ushr 2)
    val g8 = (g6 shl 2) or (g6 ushr 4)
    val b8 = (b5 shl 3) or (b5 ushr 2)
    return (0xFF shl 24) or (r8 shl 16) or (g8 shl 8) or b8
  }
}
