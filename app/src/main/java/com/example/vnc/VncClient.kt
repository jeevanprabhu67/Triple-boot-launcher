package com.example.vnc

import android.graphics.Bitmap
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface VncConnectionState {
  data object Disconnected : VncConnectionState

  data class Connecting(val target: String) : VncConnectionState

  data class Connected(
    val host: String,
    val port: Int,
    val desktopName: String,
    val width: Int,
    val height: Int,
    val lowRam16Bit: Boolean,
  ) : VncConnectionState

  data class Error(val message: String, val host: String, val port: Int) : VncConnectionState
}

data class VncFrameState(
  val bitmap: Bitmap? = null,
  val frameVersion: Long = 0L,
  val width: Int = 0,
  val height: Int = 0,
)

class VncClient(private val scope: CoroutineScope) {

  private val _connectionState = MutableStateFlow<VncConnectionState>(VncConnectionState.Disconnected)
  val connectionState: StateFlow<VncConnectionState> = _connectionState.asStateFlow()

  private val _frameState = MutableStateFlow(VncFrameState())
  val frameState: StateFlow<VncFrameState> = _frameState.asStateFlow()

  private var socket: Socket? = null
  private var outStream: DataOutputStream? = null
  private var readerJob: Job? = null
  private var pollJob: Job? = null
  private val writeLock = Any()
  private val running = AtomicBoolean(false)

  private var fbWidth = 0
  private var fbHeight = 0
  private var pixelBuffer = IntArray(0)
  private var backingBitmap: Bitmap? = null
  private var use16Bit = true

  fun connect(host: String, port: Int, password: String, lowRam16Bit: Boolean) {
    disconnect()
    use16Bit = lowRam16Bit
    _connectionState.value = VncConnectionState.Connecting("$host:$port")
    running.set(true)

    readerJob =
      scope.launch(Dispatchers.IO) {
        try {
          val sock = Socket()
          sock.tcpNoDelay = true
          sock.soTimeout = 15000
          sock.connect(InetSocketAddress(host, port), 4500)
          socket = sock

          val input = DataInputStream(BufferedInputStream(sock.getInputStream(), 65536))
          val output = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), 8192))
          outStream = output

          // 1. ProtocolVersion handshake
          val versionBytes = ByteArray(12)
          input.readFully(versionBytes)
          val serverVersion = String(versionBytes, Charsets.US_ASCII)
          if (!serverVersion.startsWith("RFB ")) {
            throw IllegalStateException("Invalid RFB server banner: $serverVersion")
          }
          val minor = serverVersion.substring(8, 11).toIntOrNull() ?: 8
          val clientVersion = if (minor >= 8) "RFB 003.008\n" else "RFB 003.003\n"
          output.write(clientVersion.toByteArray(Charsets.US_ASCII))
          output.flush()

          // 2. Security negotiation
          if (minor >= 7) {
            val count = input.readUnsignedByte()
            if (count == 0) {
              val len = input.readInt()
              val reason = ByteArray(len.coerceIn(0, 4096))
              input.readFully(reason)
              throw IllegalStateException("VNC rejected connection: ${String(reason)}")
            }
            val secTypes = ByteArray(count)
            input.readFully(secTypes)
            val chosenType =
              when {
                secTypes.contains(1.toByte()) && password.isEmpty() -> 1
                secTypes.contains(2.toByte()) -> 2
                secTypes.contains(1.toByte()) -> 1
                else -> throw IllegalStateException("Unsupported VNC security types")
              }
            output.writeByte(chosenType)
            output.flush()

            if (chosenType == 2) {
              val challenge = ByteArray(16)
              input.readFully(challenge)
              val response = RfbProtocolHelper.encryptVncChallenge(challenge, password)
              output.write(response)
              output.flush()
            }
            if (minor >= 8 || chosenType == 2) {
              val secResult = input.readInt()
              if (secResult != 0) {
                throw IllegalStateException("VNC authentication failed (code $secResult)")
              }
            }
          } else {
            val secType = input.readInt()
            when (secType) {
              0 -> throw IllegalStateException("VNC server refused connection")
              1 -> Unit
              2 -> {
                val challenge = ByteArray(16)
                input.readFully(challenge)
                val response = RfbProtocolHelper.encryptVncChallenge(challenge, password)
                output.write(response)
                output.flush()
                if (input.readInt() != 0) {
                  throw IllegalStateException("VNC authentication failed")
                }
              }
              else -> throw IllegalStateException("Unsupported RFB 3.3 security type: $secType")
            }
          }

          // 3. ClientInit (shared = 1)
          output.writeByte(1)
          output.flush()

          // 4. ServerInit
          val initWidth = input.readUnsignedShort()
          val initHeight = input.readUnsignedShort()
          val serverPf = ByteArray(16)
          input.readFully(serverPf)
          val nameLen = input.readInt().coerceIn(0, 1024)
          val nameBytes = ByteArray(nameLen)
          input.readFully(nameBytes)
          val desktopName = String(nameBytes, Charsets.UTF_8).ifBlank { "Linux Desktop" }

          allocateFramebuffer(initWidth, initHeight, lowRam16Bit)

          // 5. SetPixelFormat (RGB565 for low-RAM Vivo Y21A smooth mode, or 32-bit BGRA/ARGB)
          sendSetPixelFormat(output, lowRam16Bit)

          // 6. SetEncodings: Raw (0), CopyRect (1), DesktopSize (-223)
          synchronized(writeLock) {
            output.writeByte(2) // SetEncodings
            output.writeByte(0) // padding
            output.writeShort(3)
            output.writeInt(1) // CopyRect
            output.writeInt(0) // Raw
            output.writeInt(-223) // DesktopSize
            output.flush()
          }

          _connectionState.value =
            VncConnectionState.Connected(
              host = host,
              port = port,
              desktopName = desktopName,
              width = initWidth,
              height = initHeight,
              lowRam16Bit = lowRam16Bit,
            )

          // Request initial full framebuffer
          requestFramebufferUpdate(incremental = false, w = initWidth, h = initHeight)

          // Start gentle incremental polling loop tuned for Helio P22 / 3GB RAM
          pollJob =
            scope.launch(Dispatchers.IO) {
              val intervalMs = if (lowRam16Bit) 95L else 55L
              while (isActive && running.get()) {
                delay(intervalMs)
                if (fbWidth > 0 && fbHeight > 0) {
                  runCatching { requestFramebufferUpdate(incremental = true, w = fbWidth, h = fbHeight) }
                }
              }
            }

          // Server-to-client message loop
          sock.soTimeout = 0
          while (isActive && running.get()) {
            val msgType = input.readUnsignedByte()
            when (msgType) {
              0 -> handleFramebufferUpdate(input, lowRam16Bit)
              1 -> { // SetColourMapEntries
                input.readUnsignedByte()
                input.readUnsignedShort()
                val numColors = input.readUnsignedShort()
                input.skipBytes(numColors * 6)
              }
              2 -> Unit // Bell
              3 -> { // ServerCutText
                input.readByte(); input.readByte(); input.readByte()
                val textLen = input.readInt().coerceIn(0, 65536)
                val skipBuf = ByteArray(textLen)
                input.readFully(skipBuf)
              }
              else -> throw IllegalStateException("Unknown RFB message type: $msgType")
            }
          }
        } catch (e: Exception) {
          if (running.get()) {
            _connectionState.value =
              VncConnectionState.Error(
                message = e.message ?: "Unable to connect to VNC server",
                host = host,
                port = port,
              )
          }
        } finally {
          running.set(false)
          pollJob?.cancel()
          runCatching { socket?.close() }
        }
      }
  }

  private fun allocateFramebuffer(width: Int, height: Int, lowRam16Bit: Boolean) {
    fbWidth = width.coerceIn(1, 3840)
    fbHeight = height.coerceIn(1, 2160)
    pixelBuffer = IntArray(fbWidth * fbHeight) { 0xFF0B0F17.toInt() }
    val config = if (lowRam16Bit) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
    backingBitmap = Bitmap.createBitmap(fbWidth, fbHeight, config)
    backingBitmap?.setPixels(pixelBuffer, 0, fbWidth, 0, 0, fbWidth, fbHeight)
    _frameState.value =
      VncFrameState(
        bitmap = backingBitmap,
        frameVersion = _frameState.value.frameVersion + 1,
        width = fbWidth,
        height = fbHeight,
      )
  }

  private fun sendSetPixelFormat(output: DataOutputStream, lowRam16Bit: Boolean) {
    synchronized(writeLock) {
      output.writeByte(0) // SetPixelFormat
      output.writeByte(0); output.writeByte(0); output.writeByte(0)
      if (lowRam16Bit) {
        output.writeByte(16) // bpp
        output.writeByte(16) // depth
        output.writeByte(0)  // little endian
        output.writeByte(1)  // true colour
        output.writeShort(31) // red max
        output.writeShort(63) // green max
        output.writeShort(31) // blue max
        output.writeByte(11) // red shift
        output.writeByte(5)  // green shift
        output.writeByte(0)  // blue shift
      } else {
        output.writeByte(32) // bpp
        output.writeByte(24) // depth
        output.writeByte(0)  // little endian
        output.writeByte(1)  // true colour
        output.writeShort(255)
        output.writeShort(255)
        output.writeShort(255)
        output.writeByte(16) // red shift (BGRA little endian -> R at byte 2)
        output.writeByte(8)  // green shift
        output.writeByte(0)  // blue shift
      }
      output.writeByte(0); output.writeByte(0); output.writeByte(0)
      output.flush()
    }
  }

  private fun requestFramebufferUpdate(incremental: Boolean, w: Int, h: Int) {
    val out = outStream ?: return
    synchronized(writeLock) {
      out.writeByte(3) // FramebufferUpdateRequest
      out.writeByte(if (incremental) 1 else 0)
      out.writeShort(0)
      out.writeShort(0)
      out.writeShort(w)
      out.writeShort(h)
      out.flush()
    }
  }

  private fun handleFramebufferUpdate(input: DataInputStream, lowRam16Bit: Boolean) {
    input.readUnsignedByte() // padding
    val numRects = input.readUnsignedShort()
    val bytesPerPixel = if (lowRam16Bit) 2 else 4
    var changed = false

    for (r in 0 until numRects) {
      val x = input.readUnsignedShort()
      val y = input.readUnsignedShort()
      val w = input.readUnsignedShort()
      val h = input.readUnsignedShort()
      val encoding = input.readInt()

      when (encoding) {
        0 -> { // Raw
          val rawBytes = ByteArray(w * h * bytesPerPixel)
          input.readFully(rawBytes)
          var idx = 0
          for (row in 0 until h) {
            val destY = y + row
            if (destY >= fbHeight) {
              idx += w * bytesPerPixel
              continue
            }
            val rowOffset = destY * fbWidth
            for (col in 0 until w) {
              val destX = x + col
              if (destX < fbWidth) {
                val argb =
                  if (lowRam16Bit) {
                    RfbProtocolHelper.rgb565ToArgb(
                      rawBytes[idx].toInt(),
                      rawBytes[idx + 1].toInt(),
                    )
                  } else {
                    val b = rawBytes[idx].toInt() and 0xFF
                    val g = rawBytes[idx + 1].toInt() and 0xFF
                    val red = rawBytes[idx + 2].toInt() and 0xFF
                    (0xFF shl 24) or (red shl 16) or (g shl 8) or b
                  }
                pixelBuffer[rowOffset + destX] = argb
              }
              idx += bytesPerPixel
            }
          }
          changed = true
        }
        1 -> { // CopyRect
          val srcX = input.readUnsignedShort()
          val srcY = input.readUnsignedShort()
          val copy = IntArray(w * h)
          for (row in 0 until h) {
            val sy = (srcY + row).coerceIn(0, fbHeight - 1)
            val sx = srcX.coerceIn(0, fbWidth - 1)
            val copyW = w.coerceAtMost(fbWidth - sx)
            System.arraycopy(pixelBuffer, sy * fbWidth + sx, copy, row * w, copyW)
          }
          for (row in 0 until h) {
            val dy = y + row
            if (dy in 0 until fbHeight && x < fbWidth) {
              val copyW = w.coerceAtMost(fbWidth - x)
              System.arraycopy(copy, row * w, pixelBuffer, dy * fbWidth + x, copyW)
            }
          }
          changed = true
        }
        -223 -> { // DesktopSize pseudo-encoding
          allocateFramebuffer(w, h, lowRam16Bit)
          val current = _connectionState.value
          if (current is VncConnectionState.Connected) {
            _connectionState.value = current.copy(width = w, height = h)
          }
        }
        else -> throw IllegalStateException("Unsupported VNC encoding: $encoding")
      }
    }

    if (changed) {
      val bmp = backingBitmap
      if (bmp != null && fbWidth > 0 && fbHeight > 0) {
        bmp.setPixels(pixelBuffer, 0, fbWidth, 0, 0, fbWidth, fbHeight)
        _frameState.value =
          VncFrameState(
            bitmap = bmp,
            frameVersion = _frameState.value.frameVersion + 1,
            width = fbWidth,
            height = fbHeight,
          )
      }
    }
  }

  fun sendPointerEvent(x: Int, y: Int, buttonMask: Int) {
    val out = outStream ?: return
    val clampedX = x.coerceIn(0, (fbWidth - 1).coerceAtLeast(0))
    val clampedY = y.coerceIn(0, (fbHeight - 1).coerceAtLeast(0))
    scope.launch(Dispatchers.IO) {
      runCatching {
        synchronized(writeLock) {
          out.writeByte(5) // PointerEvent
          out.writeByte(buttonMask)
          out.writeShort(clampedX)
          out.writeShort(clampedY)
          out.flush()
        }
      }
    }
  }

  fun sendKeyPress(keySym: Int, ctrl: Boolean = false, alt: Boolean = false) {
    val out = outStream ?: return
    scope.launch(Dispatchers.IO) {
      runCatching {
        synchronized(writeLock) {
          if (ctrl) writeKeyEvent(out, true, 0xFFE3)
          if (alt) writeKeyEvent(out, true, 0xFFE9)
          writeKeyEvent(out, true, keySym)
          writeKeyEvent(out, false, keySym)
          if (alt) writeKeyEvent(out, false, 0xFFE9)
          if (ctrl) writeKeyEvent(out, false, 0xFFE3)
          out.flush()
        }
      }
    }
  }

  fun sendText(text: String) {
    val out = outStream ?: return
    scope.launch(Dispatchers.IO) {
      runCatching {
        synchronized(writeLock) {
          for (ch in text) {
            val sym =
              when (ch) {
                '\n' -> 0xFF0D
                '\t' -> 0xFF09
                else -> ch.code
              }
            writeKeyEvent(out, true, sym)
            writeKeyEvent(out, false, sym)
          }
          out.flush()
        }
      }
    }
  }

  private fun writeKeyEvent(out: DataOutputStream, down: Boolean, keySym: Int) {
    out.writeByte(4)
    out.writeByte(if (down) 1 else 0)
    out.writeShort(0)
    out.writeInt(keySym)
  }

  fun disconnect() {
    running.set(false)
    pollJob?.cancel()
    readerJob?.cancel()
    runCatching { socket?.close() }
    socket = null
    outStream = null
    _connectionState.value = VncConnectionState.Disconnected
  }
}
