package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DiagnosticPreferences
import com.example.data.DiagnosticPreferencesRepository
import com.example.obd.BluetoothDeviceItem
import com.example.obd.BoostUnit
import com.example.obd.ConnectionStatus
import com.example.obd.ConsoleDirection
import com.example.obd.ConsoleEntry
import com.example.obd.DtcDatabase
import com.example.obd.DtcEntry
import com.example.obd.DtcStatus
import com.example.obd.Elm327BluetoothClient
import com.example.obd.ElmProtocol
import com.example.obd.LiveTelemetry
import com.example.obd.ObdProtocolParser
import com.example.obd.PollingProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab {
  DASHBOARD,
  DTC,
  CONNECTION,
  CONSOLE,
}

data class DiagnosticUiState(
  val currentTab: AppTab = AppTab.DASHBOARD,
  val hasBluetoothPermission: Boolean = false,
  val isBluetoothSupported: Boolean = true,
  val isBluetoothEnabled: Boolean = false,
  val isDiscovering: Boolean = false,
  val devices: List<BluetoothDeviceItem> = emptyList(),
  val connectionStatus: ConnectionStatus = ConnectionStatus.Disconnected,
  val telemetry: LiveTelemetry = LiveTelemetry(),
  val isPollingActive: Boolean = false,
  val logPollingToConsole: Boolean = false,
  val isScanningDtc: Boolean = false,
  val isClearingDtc: Boolean = false,
  val scannedDtcs: List<DtcEntry> = emptyList(),
  val lastDtcScanMessage: String? = null,
  val dtcSearchQuery: String = "",
  val referenceDtcs: List<DtcEntry> = DtcDatabase.search(""),
  val consoleLogs: List<ConsoleEntry> = emptyList(),
  val preferences: DiagnosticPreferences = DiagnosticPreferences(),
  val bannerNotice: String? = null,
)

class DiagnosticViewModel(application: Application) : AndroidViewModel(application) {

  private val client = Elm327BluetoothClient(application)
  private val prefsRepo = DiagnosticPreferencesRepository(application)

  private val _uiState = MutableStateFlow(DiagnosticUiState())
  val uiState: StateFlow<DiagnosticUiState> = _uiState.asStateFlow()

  private var pollingJob: Job? = null
  private var connectJob: Job? = null
  private var logSequence = 0L
  private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

  init {
    refreshBluetoothState()
    viewModelScope.launch {
      prefsRepo.preferences.collect { prefs ->
        _uiState.update { it.copy(preferences = prefs) }
      }
    }
    appendConsoleLog(
      ConsoleDirection.SYSTEM,
      "VM Диагност готов. Автомобиль: Dodge Caravan 1998 • 2.5 TD VM Motori.",
    )
  }

  fun selectTab(tab: AppTab) {
    _uiState.update { it.copy(currentTab = tab) }
  }

  fun dismissBannerNotice() {
    _uiState.update { it.copy(bannerNotice = null) }
  }

  fun refreshBluetoothState() {
    val hasPerm = Elm327BluetoothClient.hasPermissions(getApplication())
    val supported = client.isBluetoothSupported()
    val enabled = client.isBluetoothEnabled()
    val bonded = if (hasPerm && supported && enabled) client.getBondedDevices() else emptyList()

    _uiState.update { state ->
      val mergedDevices =
        (bonded + state.devices.filter { !it.isBonded })
          .distinctBy { it.address }
          .sortedWith(
            compareByDescending<BluetoothDeviceItem> { it.isBonded }
              .thenByDescending { it.isLikelyElm }
              .thenBy { it.name }
          )
      state.copy(
        hasBluetoothPermission = hasPerm,
        isBluetoothSupported = supported,
        isBluetoothEnabled = enabled,
        devices = mergedDevices,
      )
    }
  }

  fun startDeviceDiscovery() {
    refreshBluetoothState()
    val state = _uiState.value
    if (!state.hasBluetoothPermission || !state.isBluetoothEnabled) return

    val started =
      client.startDiscovery(
        onDeviceFound = { found ->
          _uiState.update { current ->
            val updated =
              (current.devices.filterNot { it.address == found.address } + found).sortedWith(
                compareByDescending<BluetoothDeviceItem> { it.isBonded }
                  .thenByDescending { it.isLikelyElm }
                  .thenBy { it.name }
              )
            current.copy(devices = updated)
          }
        },
        onFinished = { _uiState.update { it.copy(isDiscovering = false) } },
      )
    _uiState.update { it.copy(isDiscovering = started) }
  }

  fun stopDeviceDiscovery() {
    client.stopDiscovery()
    _uiState.update { it.copy(isDiscovering = false) }
  }

  fun connectToDevice(device: BluetoothDeviceItem) {
    connectJob?.cancel()
    stopPolling()
    stopDeviceDiscovery()

    val prefs = _uiState.value.preferences
    connectJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            connectionStatus = ConnectionStatus.Connecting(device.name),
            bannerNotice = null,
          )
        }
        val result =
          client.connectAndInitialize(
            address = device.address,
            deviceName = device.name,
            protocol = prefs.preferredProtocol,
            slowKLineTiming = prefs.slowKLineTiming,
            onProgress = { step ->
              _uiState.update { it.copy(connectionStatus = ConnectionStatus.Initializing(step)) }
            },
            onLog = { dir, text -> appendConsoleLog(dir, text) },
          )

        result
          .onSuccess { connected ->
            prefsRepo.saveLastAdapter(device.address, device.name)
            _uiState.update {
              it.copy(
                connectionStatus = connected,
                bannerNotice =
                  if (connected.ecuResponding) {
                    "Связь с ЭБУ установлена (${connected.activeProtocol})"
                  } else {
                    "ELM327 подключен, но ЭБУ молчит. Включите зажигание (ON) и проверьте протокол."
                  },
              )
            }
            // Fetch initial voltage and supported PIDs
            readVoltageAndSupportedPids()
            if (connected.ecuResponding) {
              startPolling()
            }
          }
          .onFailure { error ->
            _uiState.update {
              it.copy(
                connectionStatus =
                  ConnectionStatus.Error(error.message ?: "Не удалось подключиться к ELM327"),
                bannerNotice = error.message ?: "Ошибка Bluetooth SPP",
              )
            }
          }
      }
  }

  fun disconnect() {
    connectJob?.cancel()
    stopPolling()
    client.disconnect()
    appendConsoleLog(ConsoleDirection.SYSTEM, "Соединение с ELM327 разорвано пользователем.")
    _uiState.update {
      it.copy(
        connectionStatus = ConnectionStatus.Disconnected,
        isPollingActive = false,
        telemetry = LiveTelemetry(),
      )
    }
  }

  private suspend fun readVoltageAndSupportedPids() {
    val logFn: (ConsoleDirection, String) -> Unit = { dir, text -> appendConsoleLog(dir, text) }
    val voltageRes = client.sendCommand("ATRV", timeoutMs = 1500L, onLog = logFn)
    val volts = voltageRes.getOrNull()?.let { ObdProtocolParser.parseVoltage(it) }

    val pid00Res = client.sendCommand("0100", timeoutMs = 7000L, onLog = logFn)
    val supported00 =
      pid00Res.getOrNull()?.let { ObdProtocolParser.parseSupportedPids(it, 0x00) }.orEmpty()

    val pid20Res =
      if ("20" in supported00) {
        delay(90)
        client.sendCommand("0120", timeoutMs = 4500L, onLog = logFn)
      } else {
        Result.failure(IllegalStateException("PID 0120 skipped"))
      }
    val supported20 =
      pid20Res.getOrNull()?.let { ObdProtocolParser.parseSupportedPids(it, 0x20) }.orEmpty()

    val allSupported = supported00 + supported20

    _uiState.update { state ->
      val currentStatus = state.connectionStatus
      val updatedStatus =
        if (currentStatus is ConnectionStatus.Connected && allSupported.isNotEmpty()) {
          currentStatus.copy(ecuResponding = true)
        } else {
          currentStatus
        }
      state.copy(
        connectionStatus = updatedStatus,
        telemetry =
          state.telemetry.copy(
            batteryVoltage = volts ?: state.telemetry.batteryVoltage,
            supportedPids = allSupported,
            lastUpdatedMillis = System.currentTimeMillis(),
          ),
      )
    }

    // Run one logged initial probe of core PIDs so values appear immediately and Terminal shows ECU answers
    if (allSupported.isNotEmpty()) {
      appendConsoleLog(
        ConsoleDirection.SYSTEM,
        "Поддержаны PID: ${allSupported.sorted().joinToString(", ")}. Запрос начальных показаний…",
      )
      delay(90)
      pollPid("010C", forceLog = true) { raw, t ->
        ObdProtocolParser.parseRpm010C(raw)?.let { t.copy(rpm = it) } ?: t
      }
      delay(90)
      pollPid("0105", forceLog = true) { raw, t ->
        ObdProtocolParser.parseCoolantTemp0105(raw)?.let { t.copy(coolantTempC = it) } ?: t
      }
      if ("0B" in allSupported) {
        delay(90)
        pollPid("010B", forceLog = true) { raw, t ->
          ObdProtocolParser.parseMapKpa010B(raw)?.let { t.copy(mapKpa = it) } ?: t
        }
      }
      if ("0D" in allSupported) {
        delay(90)
        pollPid("010D", forceLog = true) { raw, t ->
          ObdProtocolParser.parseSpeedKmh010D(raw)?.let { t.copy(speedKmh = it) } ?: t
        }
      }
    }
  }

  fun togglePolling() {
    if (_uiState.value.isPollingActive) {
      stopPolling()
    } else {
      startPolling()
    }
  }

  fun startPolling() {
    if (_uiState.value.connectionStatus !is ConnectionStatus.Connected) return
    pollingJob?.cancel()
    _uiState.update { it.copy(isPollingActive = true) }

    pollingJob =
      viewModelScope.launch {
        var cycle = 0
        while (isActive && client.isSocketConnected()) {
          val prefs = _uiState.value.preferences
          val supported = _uiState.value.telemetry.supportedPids

          // Core 3 PIDs for VM Motori 2.5 TD: RPM, Coolant Temp, MAP (Boost) with ISO 9141 P3 pacing
          pollPid("010C") { raw, t ->
            ObdProtocolParser.parseRpm010C(raw)?.let { t.copy(rpm = it) } ?: t
          }
          delay(80)
          pollPid("0105") { raw, t ->
            ObdProtocolParser.parseCoolantTemp0105(raw)?.let { t.copy(coolantTempC = it) } ?: t
          }
          if (supported.isEmpty() || "0B" in supported) {
            delay(80)
            pollPid("010B") { raw, t ->
              ObdProtocolParser.parseMapKpa010B(raw)?.let { t.copy(mapKpa = it) } ?: t
            }
          }

          if (prefs.pollingProfile == PollingProfile.FULL_DIESEL) {
            if (supported.isEmpty() || "0D" in supported) {
              delay(80)
              pollPid("010D") { raw, t ->
                ObdProtocolParser.parseSpeedKmh010D(raw)?.let { t.copy(speedKmh = it) } ?: t
              }
            }
            if (cycle % 3 == 0) {
              if ("10" in supported) {
                delay(80)
                pollPid("0110") { raw, t ->
                  ObdProtocolParser.parseMaf0110(raw)?.let { t.copy(mafGramsPerSec = it) } ?: t
                }
              }
              if (supported.isEmpty() || "0F" in supported) {
                delay(80)
                pollPid("010F") { raw, t ->
                  ObdProtocolParser.parseIntakeAirTemp010F(raw)?.let { t.copy(intakeAirTempC = it) }
                    ?: t
                }
              }
              if (supported.isEmpty() || "04" in supported) {
                delay(80)
                pollPid("0104") { raw, t ->
                  ObdProtocolParser.parseEngineLoad0104(raw)?.let { t.copy(engineLoadPct = it) } ?: t
                }
              }
              if (supported.isEmpty() || "11" in supported) {
                delay(80)
                pollPid("0111") { raw, t ->
                  ObdProtocolParser.parseThrottle0111(raw)?.let { t.copy(throttlePct = it) } ?: t
                }
              }
              if ("33" in supported) {
                delay(80)
                pollPid("0133") { raw, t ->
                  ObdProtocolParser.parseBaroKpa0133(raw)?.let { t.copy(baroKpa = it) } ?: t
                }
              }
              delay(80)
              pollPid("0101") { raw, t ->
                ObdProtocolParser.parseMonitorStatus0101(raw)?.let { (mil, count) ->
                  t.copy(milOn = mil, ecuDtcCount = count)
                } ?: t
              }
            }
          }

          val voltageEveryCycles = if (prefs.pollingProfile == PollingProfile.FAST_CORE) 6 else 3
          if (cycle % voltageEveryCycles == 0) {
            val logFn: (ConsoleDirection, String) -> Unit =
              if (_uiState.value.logPollingToConsole) {
                { dir, text -> appendConsoleLog(dir, text) }
              } else {
                { _, _ -> }
              }
            val rv = client.sendCommand("ATRV", timeoutMs = 1500L, onLog = logFn)
            rv.getOrNull()?.let { raw ->
              ObdProtocolParser.parseVoltage(raw)?.let { volts ->
                _uiState.update { it.copy(telemetry = it.telemetry.copy(batteryVoltage = volts)) }
              }
            }
          }

          cycle++
          delay(prefs.pollingIntervalMs)
        }

        if (!client.isSocketConnected() && _uiState.value.connectionStatus is ConnectionStatus.Connected) {
          _uiState.update {
            it.copy(
              isPollingActive = false,
              connectionStatus = ConnectionStatus.Error("Соединение Bluetooth потеряно"),
            )
          }
        }
      }
  }

  fun stopPolling() {
    pollingJob?.cancel()
    pollingJob = null
    _uiState.update { it.copy(isPollingActive = false) }
  }

  private suspend fun stopPollingAndAwait() {
    val job = pollingJob
    pollingJob = null
    _uiState.update { it.copy(isPollingActive = false) }
    job?.cancel()
    job?.join()
  }

  fun toggleLogPollingToConsole() {
    _uiState.update { it.copy(logPollingToConsole = !it.logPollingToConsole) }
  }

  private suspend fun pollPid(
    pidCommand: String,
    forceLog: Boolean = false,
    reducer: (String, LiveTelemetry) -> LiveTelemetry,
  ) {
    if (!client.isSocketConnected()) return
    val shouldLog = forceLog || _uiState.value.logPollingToConsole
    val logFn: (ConsoleDirection, String) -> Unit =
      if (shouldLog) {
        { dir, text -> appendConsoleLog(dir, text) }
      } else {
        { _, _ -> }
      }
    val result = client.sendCommand(pidCommand, timeoutMs = 5500L, onLog = logFn)
    val raw = result.getOrNull() ?: return
    if (ObdProtocolParser.isNoDataOrError(raw)) return

    _uiState.update { state ->
      val updatedTelemetry =
        reducer(raw, state.telemetry).copy(lastUpdatedMillis = System.currentTimeMillis())
      val status = state.connectionStatus
      val updatedStatus =
        if (status is ConnectionStatus.Connected && !status.ecuResponding) {
          status.copy(ecuResponding = true)
        } else {
          status
        }
      state.copy(telemetry = updatedTelemetry, connectionStatus = updatedStatus)
    }
  }

  fun scanDtcCodes() {
    if (_uiState.value.connectionStatus !is ConnectionStatus.Connected) {
      _uiState.update { it.copy(bannerNotice = "Сначала подключите адаптер ELM327") }
      return
    }
    val wasPolling = _uiState.value.isPollingActive

    viewModelScope.launch {
      if (wasPolling) stopPollingAndAwait()
      _uiState.update { it.copy(isScanningDtc = true, lastDtcScanMessage = null) }

      val storedResp =
        client.sendCommand("03", timeoutMs = 6000L) { dir, text -> appendConsoleLog(dir, text) }
      delay(90)
      val pendingResp =
        client.sendCommand("07", timeoutMs = 6000L) { dir, text -> appendConsoleLog(dir, text) }
      delay(90)
      // Also probe KWP2000 Bosch extended DTC memory (Service 18 ReadDTCByStatus)
      val kwp18Resp =
        client.sendCommand("1800FF00", timeoutMs = 4500L) { dir, text -> appendConsoleLog(dir, text) }
      delay(90)
      val statusResp =
        client.sendCommand("0101", timeoutMs = 4500L) { dir, text -> appendConsoleLog(dir, text) }

      val storedCodes =
        storedResp.getOrNull()?.let { ObdProtocolParser.parseDtcCodes(it, "43") }.orEmpty()
      val pendingCodes =
        pendingResp
          .getOrNull()
          ?.let { ObdProtocolParser.parseDtcCodes(it, "47") }
          .orEmpty()
          .filterNot { it in storedCodes }
      val kwpCodes =
        kwp18Resp
          .getOrNull()
          ?.let { ObdProtocolParser.parseKwp18DtcCodes(it) }
          .orEmpty()
          .filterNot { it in storedCodes || it in pendingCodes }

      val monitorStatus = statusResp.getOrNull()?.let { ObdProtocolParser.parseMonitorStatus0101(it) }

      val combined =
        storedCodes.map { DtcDatabase.lookup(it, DtcStatus.STORED) } +
          pendingCodes.map { DtcDatabase.lookup(it, DtcStatus.PENDING) } +
          kwpCodes.map { DtcDatabase.lookup(it, DtcStatus.KWP_EXTENDED) }

      val scanMsg =
        when {
          storedResp.isFailure -> "Ошибка связи при чтении кодов (03)"
          combined.isEmpty() && ObdProtocolParser.isNoDataOrError(storedResp.getOrNull().orEmpty()) ->
            "ЭБУ ответил NO DATA на режим 03/18. Смените протокол (ATSP3/4/5) или считайте 2-значный код ключом (ON-OFF-ON-OFF-ON)."
          combined.isEmpty() -> "Ошибок в памяти ЭБУ не обнаружено (03, 07, KWP 18)."
          else -> "Найдено ошибок: ${combined.size}"
        }

      _uiState.update { state ->
        state.copy(
          isScanningDtc = false,
          scannedDtcs = combined,
          lastDtcScanMessage = scanMsg,
          telemetry =
            if (monitorStatus != null) {
              state.telemetry.copy(milOn = monitorStatus.first, ecuDtcCount = monitorStatus.second)
            } else {
              state.telemetry
            },
        )
      }

      if (wasPolling) {
        startPolling()
      }
    }
  }

  fun clearDtcCodes() {
    if (_uiState.value.connectionStatus !is ConnectionStatus.Connected) return
    val wasPolling = _uiState.value.isPollingActive

    viewModelScope.launch {
      if (wasPolling) stopPollingAndAwait()
      _uiState.update { it.copy(isClearingDtc = true) }
      val resp =
        client.sendCommand("04", timeoutMs = 6000L) { dir, text -> appendConsoleLog(dir, text) }
      val raw = resp.getOrNull().orEmpty()
      val success = resp.isSuccess && !ObdProtocolParser.isNoDataOrError(raw)

      _uiState.update { state ->
        state.copy(
          isClearingDtc = false,
          scannedDtcs = if (success) emptyList() else state.scannedDtcs,
          lastDtcScanMessage =
            if (success) "Коды ошибок сброшены (Mode 04 выполнен)."
            else "Не удалось сбросить ошибки: $raw",
          telemetry =
            if (success) state.telemetry.copy(milOn = false, ecuDtcCount = 0)
            else state.telemetry,
        )
      }
      if (wasPolling) {
        startPolling()
      }
    }
  }

  fun updateDtcSearch(query: String) {
    _uiState.update {
      it.copy(dtcSearchQuery = query, referenceDtcs = DtcDatabase.search(query))
    }
  }

  fun sendManualCommand(command: String) {
    val trimmed = command.trim()
    if (trimmed.isEmpty()) return

    if (_uiState.value.connectionStatus !is ConnectionStatus.Connected) {
      appendConsoleLog(ConsoleDirection.SYSTEM, "Сначала подключите ELM327 для отправки «$trimmed».")
      return
    }

    viewModelScope.launch {
      val wasPolling = _uiState.value.isPollingActive
      if (wasPolling) stopPollingAndAwait()

      client.sendCommand(trimmed, timeoutMs = 7000L) { dir, text -> appendConsoleLog(dir, text) }

      if (trimmed.startsWith("ATSP", ignoreCase = true)) {
        val dp = client.sendCommand("ATDP", timeoutMs = 1500L)
        val proto =
          dp.getOrNull()?.let { ObdProtocolParser.cleanResponseLines(it).firstOrNull() }
        if (!proto.isNullOrBlank()) {
          _uiState.update { state ->
            val conn = state.connectionStatus
            if (conn is ConnectionStatus.Connected) {
              state.copy(connectionStatus = conn.copy(activeProtocol = proto))
            } else state
          }
        }
      }

      if (wasPolling) startPolling()
    }
  }

  fun clearConsole() {
    _uiState.update { it.copy(consoleLogs = emptyList()) }
  }

  fun setPreferredProtocol(protocol: ElmProtocol) {
    viewModelScope.launch {
      prefsRepo.setPreferredProtocol(protocol)
      if (_uiState.value.connectionStatus is ConnectionStatus.Connected) {
        val wasPolling = _uiState.value.isPollingActive
        stopPollingAndAwait()
        appendConsoleLog(ConsoleDirection.SYSTEM, "Переключение протокола на ${protocol.shortName}…")
        val switchRes = client.switchProtocol(protocol) { dir, text -> appendConsoleLog(dir, text) }
        switchRes.onSuccess { (activeProto, ecuReady) ->
          _uiState.update { state ->
            val conn = state.connectionStatus
            if (conn is ConnectionStatus.Connected) {
              state.copy(
                connectionStatus = conn.copy(activeProtocol = activeProto, ecuResponding = ecuReady),
                bannerNotice =
                  if (ecuReady) "Протокол $activeProto активен"
                  else "Протокол $activeProto выбран, но 0100 не ответил",
              )
            } else state
          }
          if (ecuReady) {
            readVoltageAndSupportedPids()
            startPolling()
          } else if (wasPolling) {
            // Keep polling stopped if ECU did not respond on this protocol
            stopPolling()
          }
        }
      }
    }
  }

  fun setPollingInterval(intervalMs: Long) {
    viewModelScope.launch { prefsRepo.setPollingInterval(intervalMs) }
  }

  fun setBoostUnit(unit: BoostUnit) {
    viewModelScope.launch { prefsRepo.setBoostUnit(unit) }
  }

  fun setSlowKLineTiming(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setSlowKLineTiming(enabled) }
  }

  fun setPollingProfile(profile: PollingProfile) {
    viewModelScope.launch { prefsRepo.setPollingProfile(profile) }
  }

  private fun appendConsoleLog(direction: ConsoleDirection, text: String) {
    val entry =
      ConsoleEntry(
        id = ++logSequence,
        timestamp = timeFormat.format(Date()),
        direction = direction,
        text = text,
      )
    _uiState.update { state ->
      val updated = (state.consoleLogs + entry).takeLast(160)
      state.copy(consoleLogs = updated)
    }
  }

  override fun onCleared() {
    super.onCleared()
    pollingJob?.cancel()
    connectJob?.cancel()
    client.stopDiscovery()
    client.disconnect()
  }
}
