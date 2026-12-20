package com.example.obd

enum class ElmProtocol(
  val atCommand: String,
  val displayName: String,
  val shortName: String,
  val description: String,
) {
  ISO_9141_2(
    atCommand = "ATSP3",
    displayName = "ISO 9141-2 (K-Line)",
    shortName = "ISO 9141-2",
    description = "Основной протокол для экспортных Dodge Caravan / Voyager 2.5 TD 1998 г.",
  ),
  AUTO(
    atCommand = "ATSP0",
    displayName = "Автопоиск протокола",
    shortName = "Авто",
    description = "ELM327 сам перебирает протоколы от CAN до ISO 9141-2 (дольше на старте).",
  ),
  KWP_5BAUD(
    atCommand = "ATSP4",
    displayName = "ISO 14230-4 KWP (5-baud)",
    shortName = "KWP 5-baud",
    description = "Медленная инициализация 5 бод для блоков Bosch EDC MSA 15.6.",
  ),
  KWP_FAST(
    atCommand = "ATSP5",
    displayName = "ISO 14230-4 KWP (Fast)",
    shortName = "KWP Fast",
    description = "Быстрая инициализация KWP2000 для более поздних ревизий ЭБУ VM.",
  ),
  J1850_VPW(
    atCommand = "ATSP2",
    displayName = "SAE J1850 VPW (Chrysler)",
    shortName = "J1850 VPW",
    description = "Шина Chrysler для американских версий Caravan и совместимых модулей.",
  ),
}

enum class BoostUnit(val label: String) {
  BAR_GAUGE("бар (изб.)"),
  KPA_ABSOLUTE("кПа (абс.)"),
}

enum class PollingProfile(
  val label: String,
  val description: String,
) {
  FAST_CORE(
    label = "Быстрый (3 PID)",
    description = "Только Обороты, ОЖ и Наддув — максимальная скорость на медленной шине 1998 г.",
  ),
  FULL_DIESEL(
    label = "Полный (все PID)",
    description = "Все доступные датчики (Обороты, ОЖ, Наддув, MAF, Скорость, Впуск, АКБ).",
  ),
}

sealed interface ConnectionStatus {
  data object Disconnected : ConnectionStatus

  data class Connecting(val deviceName: String) : ConnectionStatus

  data class Initializing(val stepLabel: String) : ConnectionStatus

  data class Connected(
    val deviceName: String,
    val deviceAddress: String,
    val adapterVersion: String,
    val activeProtocol: String,
    val ecuResponding: Boolean,
    val isSuspiciousCloneV21: Boolean = false,
  ) : ConnectionStatus

  data class Error(val message: String) : ConnectionStatus
}

data class BluetoothDeviceItem(
  val name: String,
  val address: String,
  val isLikelyElm: Boolean,
  val isBonded: Boolean,
)

data class LiveTelemetry(
  val rpm: Int? = null,
  val coolantTempC: Int? = null,
  val intakeAirTempC: Int? = null,
  val mapKpa: Int? = null,
  val baroKpa: Int? = null,
  val mafGramsPerSec: Float? = null,
  val speedKmh: Int? = null,
  val engineLoadPct: Float? = null,
  val throttlePct: Float? = null,
  val batteryVoltage: Float? = null,
  val milOn: Boolean? = null,
  val ecuDtcCount: Int? = null,
  val supportedPids: Set<String> = emptySet(),
  val lastUpdatedMillis: Long = 0L,
) {
  val boostBarGauge: Float?
    get() {
      val map = mapKpa ?: return null
      val atm = baroKpa ?: 101
      return (map - atm) / 100f
    }
}

enum class DtcStatus(val labelRu: String) {
  STORED("Сохранённая (03)"),
  PENDING("Ожидающая (07)"),
  KWP_EXTENDED("KWP Bosch (18)"),
  DRB_BLINK("Ключ / DRB-III"),
  REFERENCE("Справочник"),
}

enum class DtcSeverity(val labelRu: String) {
  CRITICAL("Критично"),
  WARNING("Внимание"),
  INFO("Инфо"),
}

data class DtcEntry(
  val code: String,
  val status: DtcStatus,
  val titleRu: String,
  val descriptionRu: String,
  val vm25HintRu: String?,
  val severity: DtcSeverity,
)

enum class ConsoleDirection {
  TX,
  RX,
  SYSTEM,
}

data class ConsoleEntry(
  val id: Long,
  val timestamp: String,
  val direction: ConsoleDirection,
  val text: String,
)
