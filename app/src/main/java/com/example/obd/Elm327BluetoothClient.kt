package com.example.obd

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class Elm327BluetoothClient(private val context: Context) {

  companion object {
    val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val elmKeywords = listOf("OBD", "ELM", "V-LINK", "VLINK", "KONNWEI", "VIECAR", "CAR", "VGATE")

    fun requiredPermissions(): Array<String> {
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
      } else {
        arrayOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN)
      }
    }

    fun hasPermissions(context: Context): Boolean {
      return requiredPermissions().all { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
      }
    }

    fun isLikelyElmAdapter(name: String?): Boolean {
      val upper = name?.uppercase().orEmpty()
      return elmKeywords.any { upper.contains(it) }
    }
  }

  private val bluetoothManager: BluetoothManager? =
    context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
  private val bluetoothAdapter: BluetoothAdapter?
    get() = bluetoothManager?.adapter

  private var socket: BluetoothSocket? = null
  private var inputStream: InputStream? = null
  private var outputStream: OutputStream? = null
  private val commandMutex = Mutex()

  private var discoveryReceiver: BroadcastReceiver? = null

  fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

  fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

  @SuppressLint("MissingPermission")
  fun getBondedDevices(): List<BluetoothDeviceItem> {
    if (!hasPermissions(context)) return emptyList()
    val adapter = bluetoothAdapter ?: return emptyList()
    return adapter.bondedDevices
      .orEmpty()
      .map { device ->
        val safeName = device.name?.takeIf { it.isNotBlank() } ?: "Bluetooth-устройство"
        BluetoothDeviceItem(
          name = safeName,
          address = device.address,
          isLikelyElm = isLikelyElmAdapter(safeName),
          isBonded = true,
        )
      }
      .sortedWith(compareByDescending<BluetoothDeviceItem> { it.isLikelyElm }.thenBy { it.name })
  }

  @SuppressLint("MissingPermission")
  fun startDiscovery(
    onDeviceFound: (BluetoothDeviceItem) -> Unit,
    onFinished: () -> Unit,
  ): Boolean {
    if (!hasPermissions(context)) return false
    val adapter = bluetoothAdapter ?: return false
    if (!adapter.isEnabled) return false

    stopDiscovery()

    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
          when (intent?.action) {
            BluetoothDevice.ACTION_FOUND -> {
              val device: BluetoothDevice? =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                  @Suppress("DEPRECATION")
                  intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
              if (device != null && hasPermissions(context)) {
                val safeName = device.name?.takeIf { it.isNotBlank() } ?: "Неизвестное устройство"
                val bonded = device.bondState == BluetoothDevice.BOND_BONDED
                onDeviceFound(
                  BluetoothDeviceItem(
                    name = safeName,
                    address = device.address,
                    isLikelyElm = isLikelyElmAdapter(safeName),
                    isBonded = bonded,
                  )
                )
              }
            }
            BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
              onFinished()
            }
          }
        }
      }

    val filter =
      IntentFilter().apply {
        addAction(BluetoothDevice.ACTION_FOUND)
        addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
      }
    ContextCompat.registerReceiver(
      context,
      receiver,
      filter,
      ContextCompat.RECEIVER_EXPORTED,
    )
    discoveryReceiver = receiver
    return adapter.startDiscovery()
  }

  @SuppressLint("MissingPermission")
  fun stopDiscovery() {
    discoveryReceiver?.let { receiver ->
      try {
        context.unregisterReceiver(receiver)
      } catch (_: IllegalArgumentException) {}
      discoveryReceiver = null
    }
    if (hasPermissions(context)) {
      try {
        if (bluetoothAdapter?.isDiscovering == true) {
          bluetoothAdapter?.cancelDiscovery()
        }
      } catch (_: SecurityException) {}
    }
  }

  @SuppressLint("MissingPermission")
  suspend fun connectAndInitialize(
    address: String,
    deviceName: String,
    protocol: ElmProtocol,
    slowKLineTiming: Boolean,
    onProgress: (String) -> Unit,
    onLog: (ConsoleDirection, String) -> Unit,
  ): Result<ConnectionStatus.Connected> =
    withContext(Dispatchers.IO) {
      if (!hasPermissions(context)) {
        return@withContext Result.failure(IllegalStateException("Нет разрешений Bluetooth"))
      }
      val adapter =
        bluetoothAdapter
          ?: return@withContext Result.failure(
            IllegalStateException("На устройстве отсутствует модуль Bluetooth")
          )
      if (!adapter.isEnabled) {
        return@withContext Result.failure(IllegalStateException("Bluetooth выключен"))
      }

      disconnectInternal()
      stopDiscovery()

      try {
        val device = adapter.getRemoteDevice(address)
        onLog(ConsoleDirection.SYSTEM, "RFCOMM подключение к $deviceName ($address)...")
        val connectedSocket = openRfcommSocketWithFallback(device)
        socket = connectedSocket
        inputStream = connectedSocket.inputStream
        outputStream = connectedSocket.outputStream

        delay(250)

        onProgress("Сброс ELM327 (ATZ)…")
        val atzResp = sendRawCommandLocked("ATZ", timeoutMs = 2500L, onLog = onLog)
        val adapterVer =
          ObdProtocolParser.cleanResponseLines(atzResp)
            .firstOrNull { it.contains("ELM", ignoreCase = true) }
            ?: "ELM327 SPP"

        onProgress("Настройка адаптера…")
        sendRawCommandLocked("ATE0", timeoutMs = 1200L, onLog = onLog)
        sendRawCommandLocked("ATL0", timeoutMs = 1200L, onLog = onLog)
        sendRawCommandLocked("ATS1", timeoutMs = 1200L, onLog = onLog)
        sendRawCommandLocked("ATH0", timeoutMs = 1200L, onLog = onLog)

        // Probe ATAL (long messages) — many broken Chinese v2.1 clones return '?' and fail ISO 9141-2
        val atalResp = sendRawCommandLocked("ATAL", timeoutMs = 1200L, onLog = onLog)
        val isCloneV21 =
          adapterVer.contains("v2.1", ignoreCase = true) && atalResp.contains("?")

        if (slowKLineTiming) {
          sendRawCommandLocked("ATAT2", timeoutMs = 1200L, onLog = onLog)
          sendRawCommandLocked("ATST96", timeoutMs = 1200L, onLog = onLog)
        } else {
          sendRawCommandLocked("ATAT1", timeoutMs = 1200L, onLog = onLog)
          sendRawCommandLocked("ATST64", timeoutMs = 1200L, onLog = onLog)
        }

        // Configure 10400 baud & ~3s K-line wakeup keepalive for 1998 ISO 9141-2 / KWP
        if (protocol == ElmProtocol.ISO_9141_2 || protocol == ElmProtocol.KWP_5BAUD) {
          sendRawCommandLocked("ATIB10", timeoutMs = 1000L, onLog = onLog)
          sendRawCommandLocked("ATSW96", timeoutMs = 1000L, onLog = onLog)
        }

        onProgress("Выбор протокола ${protocol.shortName}…")
        sendRawCommandLocked(protocol.atCommand, timeoutMs = 1500L, onLog = onLog)

        // Probe ECU handshake (ISO 9141-2 5-baud init can take 4-5 seconds)
        onProgress("Проверка связи с ЭБУ (0100)…")
        val pid00Resp = sendRawCommandLocked("0100", timeoutMs = 7000L, onLog = onLog)
        val ecuReady =
          !ObdProtocolParser.isNoDataOrError(pid00Resp) &&
            ObdProtocolParser.extractPidPayloadBytes(pid00Resp, "4100") != null

        val dpResp = sendRawCommandLocked("ATDP", timeoutMs = 1500L, onLog = onLog)
        val activeProto =
          ObdProtocolParser.cleanResponseLines(dpResp).firstOrNull()?.takeIf { it.isNotBlank() }
            ?: protocol.displayName

        if (!ecuReady) {
          onLog(
            ConsoleDirection.SYSTEM,
            "Адаптер ELM327 отвечает, но ЭБУ пока не ответил на 0100. Проверьте включение зажигания (ON) или смените протокол (ATSP0 / ATSP3 / ATSP4).",
          )
        }
        if (isCloneV21) {
          onLog(
            ConsoleDirection.SYSTEM,
            "ВНИМАНИЕ: обнаружен упрощённый клон ELM327 v2.1 (не поддерживает ATAL). Такие адаптеры часто теряют связь с ISO 9141-2 на машинах 1998 г. Лучше использовать ELM327 v1.5 на чипе PIC18F25K80.",
          )
        }

        Result.success(
          ConnectionStatus.Connected(
            deviceName = deviceName,
            deviceAddress = address,
            adapterVersion = adapterVer,
            activeProtocol = activeProto,
            ecuResponding = ecuReady,
            isSuspiciousCloneV21 = isCloneV21,
          )
        )
      } catch (e: Exception) {
        onLog(ConsoleDirection.SYSTEM, "Ошибка подключения: ${e.message ?: "неизвестный сбой"}")
        disconnectInternal()
        Result.failure(e)
      }
    }

  suspend fun switchProtocol(
    protocol: ElmProtocol,
    onLog: (ConsoleDirection, String) -> Unit,
  ): Result<Pair<String, Boolean>> =
    withContext(Dispatchers.IO) {
      try {
        // Close active ISO 9141-2 / KWP session cleanly before switching protocol
        sendRawCommandLocked("ATPC", timeoutMs = 1500L, onLog = onLog)
        delay(300)
        if (protocol == ElmProtocol.ISO_9141_2 || protocol == ElmProtocol.KWP_5BAUD) {
          sendRawCommandLocked("ATIB10", timeoutMs = 1000L, onLog = onLog)
        }
        sendRawCommandLocked(protocol.atCommand, timeoutMs = 1500L, onLog = onLog)
        val pid00Resp = sendRawCommandLocked("0100", timeoutMs = 7000L, onLog = onLog)
        val ecuReady =
          !ObdProtocolParser.isNoDataOrError(pid00Resp) &&
            ObdProtocolParser.extractPidPayloadBytes(pid00Resp, "4100") != null
        val dpResp = sendRawCommandLocked("ATDP", timeoutMs = 1500L, onLog = onLog)
        val activeProto =
          ObdProtocolParser.cleanResponseLines(dpResp).firstOrNull()?.takeIf { it.isNotBlank() }
            ?: protocol.displayName
        Result.success(activeProto to ecuReady)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  @SuppressLint("MissingPermission")
  private fun openRfcommSocketWithFallback(device: BluetoothDevice): BluetoothSocket {
    return try {
      val primary = device.createRfcommSocketToServiceRecord(SPP_UUID)
      primary.connect()
      primary
    } catch (primaryError: IOException) {
      // Fallback for Chinese ELM327 clones that fail standard SDP channel lookup
      try {
        val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
        val fallback = method.invoke(device, 1) as BluetoothSocket
        fallback.connect()
        fallback
      } catch (fallbackError: Exception) {
        throw IOException(
          "Не удалось открыть канал Bluetooth SPP: ${primaryError.message}",
          fallbackError,
        )
      }
    }
  }

  suspend fun sendCommand(
    command: String,
    timeoutMs: Long = 5500L,
    onLog: (ConsoleDirection, String) -> Unit = { _, _ -> },
  ): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        val response = sendRawCommandLocked(command, timeoutMs, onLog)
        Result.success(response)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private suspend fun sendRawCommandLocked(
    command: String,
    timeoutMs: Long,
    onLog: (ConsoleDirection, String) -> Unit,
  ): String {
    return commandMutex.withLock {
      val out = outputStream ?: throw IOException("Соединение с ELM327 закрыто")
      val input = inputStream ?: throw IOException("Поток чтения ELM327 закрыт")

      // Drain any stale buffered bytes before sending a new command
      while (input.available() > 0) {
        input.read()
      }

      val cleanCmd = command.trim()
      onLog(ConsoleDirection.TX, cleanCmd)
      out.write("$cleanCmd\r".toByteArray(Charsets.US_ASCII))
      out.flush()

      val response = readUntilPrompt(input, timeoutMs)
      val logDisplay = ObdProtocolParser.cleanResponseLines(response).joinToString(" | ").ifBlank { "(пусто)" }
      onLog(ConsoleDirection.RX, logDisplay)
      response
    }
  }

  private suspend fun readUntilPrompt(input: InputStream, timeoutMs: Long): String {
    return withTimeout(timeoutMs) {
      val sb = StringBuilder()
      val buffer = ByteArray(256)
      while (true) {
        if (input.available() > 0) {
          val read = input.read(buffer)
          if (read == -1) throw IOException("Bluetooth-соединение разорвано")
          val chunk = String(buffer, 0, read, Charsets.US_ASCII)
          sb.append(chunk)
          if (chunk.contains('>')) {
            break
          }
        } else {
          delay(25)
        }
      }
      sb.toString()
    }
  }

  fun isSocketConnected(): Boolean = socket?.isConnected == true

  fun disconnect() {
    disconnectInternal()
  }

  private fun disconnectInternal() {
    try {
      inputStream?.close()
    } catch (_: Exception) {}
    try {
      outputStream?.close()
    } catch (_: Exception) {}
    try {
      socket?.close()
    } catch (_: Exception) {}
    inputStream = null
    outputStream = null
    socket = null
  }
}
