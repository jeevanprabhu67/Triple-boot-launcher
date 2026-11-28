package com.example

import android.view.KeyEvent
import com.example.data.BootPreferencesRepository
import com.example.data.defaultVncProfiles
import com.example.vnc.RfbProtocolHelper
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun rfbKeyBitReversal_matchesRfbSpec() {
    val input = byteArrayOf(0x01, 0x80.toByte(), 0x55)
    val reversed = RfbProtocolHelper.reverseBitsPerByte(input)
    assertArrayEquals(
      byteArrayOf(0x80.toByte(), 0x01, 0xAA.toByte(), 0, 0, 0, 0, 0),
      reversed,
    )
  }

  @Test
  fun rgb565ToArgb_decodesPureRedGreenBlue() {
    // Pure Red in RGB565 = 0xF800 -> low=0x00, high=0xF8
    assertEquals(0xFFFF0000.toInt(), RfbProtocolHelper.rgb565ToArgb(0x00, 0xF8))
    // Pure Green in RGB565 = 0x07E0 -> low=0xE0, high=0x07
    assertEquals(0xFF00FF00.toInt(), RfbProtocolHelper.rgb565ToArgb(0xE0, 0x07))
    // Pure Blue in RGB565 = 0x001F -> low=0x1F, high=0x00
    assertEquals(0xFF0000FF.toInt(), RfbProtocolHelper.rgb565ToArgb(0x1F, 0x00))
  }

  @Test
  fun x11KeySym_mapsControlKeysAndAscii() {
    assertEquals(0xFF0D, RfbProtocolHelper.androidKeyToX11KeySym(KeyEvent.KEYCODE_ENTER, 0))
    assertEquals(0xFF1B, RfbProtocolHelper.androidKeyToX11KeySym(KeyEvent.KEYCODE_ESCAPE, 0))
    assertEquals('a'.code, RfbProtocolHelper.androidKeyToX11KeySym(KeyEvent.KEYCODE_A, 'a'.code))
  }

  @Test
  fun vncProfileSerialization_roundTripsCleanly() {
    val profiles = defaultVncProfiles()
    val raw = BootPreferencesRepository.serializeProfiles(profiles)
    val parsed = BootPreferencesRepository.deserializeProfiles(raw)
    assertEquals(profiles, parsed)
  }
}
