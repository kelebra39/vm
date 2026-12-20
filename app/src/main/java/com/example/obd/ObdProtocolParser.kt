package com.example.obd

import kotlin.math.roundToInt

/**
 * Pure parser for ELM327 ASCII responses and standard/Chrysler OBD-II hexadecimal frames.
 */
object ObdProtocolParser {

  private val errorMarkers =
    listOf(
      "NO DATA",
      "UNABLE TO CONNECT",
      "BUS INIT",
      "BUS BUSY",
      "FB ERROR",
      "CAN ERROR",
      "STOPPED",
      "BUFFER FULL",
      "DATA ERROR",
      "ERROR",
      "?",
    )

  fun cleanResponseLines(raw: String): List<String> {
    return raw
      .replace("\r", "\n")
      .split("\n")
      .map { it.replace(">", "").trim() }
      .filter { it.isNotEmpty() }
      .filterNot { line ->
        line.equals("SEARCHING...", ignoreCase = true) ||
          line.startsWith("BUS INIT:", ignoreCase = true) && !line.contains("ERROR", true)
      }
  }

  fun isNoDataOrError(raw: String): Boolean {
    val upper = raw.uppercase()
    if (errorMarkers.any { upper.contains(it) }) return true
    val compact = upper.replace(Regex("""[^0-9A-F]"""), "")
    return compact.startsWith("7F")
  }

  fun parseVoltage(raw: String): Float? {
    val match = Regex("""(\d{1,2}(?:[.,]\d{1,2})?)\s*V?""", RegexOption.IGNORE_CASE).find(raw.trim())
      ?: return null
    val value = match.groupValues[1].replace(',', '.').toFloatOrNull() ?: return null
    return value.takeIf { it in 5.0f..20.0f }
  }

  /**
   * Extracts hex byte values from a response line matching an expected OBD response header
   * (e.g., mode "41" and pid "0C" -> returns bytes after "41 0C").
   */
  fun extractPidPayloadBytes(raw: String, expectedHeaderHex: String): List<Int>? {
    val normalizedTarget = expectedHeaderHex.uppercase().replace(" ", "")
    for (line in cleanResponseLines(raw)) {
      if (isNoDataOrError(line)) continue
      val hexOnly = stripOptionalCanOrIsoHeader(line, normalizedTarget) ?: continue
      val afterHeader = hexOnly.removePrefix(normalizedTarget)
      if (afterHeader.length >= 2 && afterHeader.length % 2 == 0) {
        return afterHeader.chunked(2).mapNotNull { it.toIntOrNull(16) }
      }
    }
    return null
  }

  private fun stripOptionalCanOrIsoHeader(line: String, expectedPrefix: String): String? {
    val compact = line.uppercase().replace(Regex("""[^0-9A-F]"""), "")
    if (compact.isEmpty() || compact.startsWith("7F")) return null
    if (compact.startsWith(expectedPrefix)) return compact
    val idx = compact.indexOf(expectedPrefix)
    if (idx in 1..8) {
      return compact.substring(idx)
    }
    return null
  }

  /**
   * Decodes Mode 01 PID 00 / 20 / 40 bitmask into a set of supported 2-digit PID hex strings
   * (for example "05", "0B", "0C", "0D").
   */
  fun parseSupportedPids(raw: String, basePidOffset: Int): Set<String> {
    val pidHex = basePidOffset.toString(16).uppercase().padStart(2, '0')
    val bytes = extractPidPayloadBytes(raw, "41$pidHex") ?: return emptySet()
    if (bytes.size < 4) return emptySet()

    val supported = mutableSetOf<String>()
    for (byteIndex in 0 until 4) {
      val b = bytes[byteIndex]
      for (bit in 7 downTo 0) {
        if ((b and (1 shl bit)) != 0) {
          val pidNumber = basePidOffset + byteIndex * 8 + (8 - bit)
          supported += pidNumber.toString(16).uppercase().padStart(2, '0')
        }
      }
    }
    return supported
  }

  /**
   * Decodes PID 0101 -> Pair(milOn, dtcCount).
   */
  fun parseMonitorStatus0101(raw: String): Pair<Boolean, Int>? {
    val bytes = extractPidPayloadBytes(raw, "4101") ?: return null
    if (bytes.isEmpty()) return null
    val a = bytes[0]
    val milOn = (a and 0x80) != 0
    val dtcCount = a and 0x7F
    return milOn to dtcCount
  }

  fun parseEngineLoad0104(raw: String): Float? {
    val bytes = extractPidPayloadBytes(raw, "4104") ?: return null
    if (bytes.size != 1 && bytes.size > 2) return null
    val a = bytes.firstOrNull() ?: return null
    return ((a * 100f / 255f) * 10f).roundToInt() / 10f
  }

  fun parseCoolantTemp0105(raw: String): Int? {
    val bytes = extractPidPayloadBytes(raw, "4105") ?: return null
    if (bytes.isEmpty() || bytes.size > 2) return null
    val a = bytes[0]
    if (a == 0xFF) return null
    val tempC = a - 40
    return tempC.takeIf { it in -35..140 }
  }

  fun parseMapKpa010B(raw: String): Int? {
    val bytes = extractPidPayloadBytes(raw, "410B") ?: return null
    if (bytes.isEmpty() || bytes.size > 2) return null
    val kpa = bytes[0]
    return kpa.takeIf { it in 15..254 }
  }

  fun parseRpm010C(raw: String): Int? {
    val bytes = extractPidPayloadBytes(raw, "410C") ?: return null
    if (bytes.size < 2 || bytes.size > 3) return null
    if (bytes[0] == 0xFF && bytes[1] == 0xFF) return null
    val rpm = ((bytes[0] * 256) + bytes[1]) / 4
    return rpm.takeIf { it in 0..6000 }
  }

  fun parseSpeedKmh010D(raw: String): Int? {
    val bytes = extractPidPayloadBytes(raw, "410D") ?: return null
    if (bytes.isEmpty() || bytes.size > 2) return null
    val kmh = bytes[0]
    return kmh.takeIf { it in 0..220 }
  }

  fun parseIntakeAirTemp010F(raw: String): Int? {
    val bytes = extractPidPayloadBytes(raw, "410F") ?: return null
    if (bytes.isEmpty() || bytes.size > 2) return null
    val a = bytes[0]
    if (a == 0xFF) return null
    val tempC = a - 40
    return tempC.takeIf { it in -35..120 }
  }

  fun parseMaf0110(raw: String): Float? {
    val bytes = extractPidPayloadBytes(raw, "4110") ?: return null
    if (bytes.size < 2 || bytes.size > 3) return null
    if (bytes[0] == 0xFF && bytes[1] == 0xFF) return null
    val value = ((bytes[0] * 256) + bytes[1]) / 100f
    return ((value * 100f).roundToInt() / 100f).takeIf { it in 0f..300f }
  }

  fun parseThrottle0111(raw: String): Float? {
    val bytes = extractPidPayloadBytes(raw, "4111") ?: return null
    if (bytes.isEmpty() || bytes.size > 2) return null
    val a = bytes[0]
    return ((a * 100f / 255f) * 10f).roundToInt() / 10f
  }

  fun parseBaroKpa0133(raw: String): Int? {
    val bytes = extractPidPayloadBytes(raw, "4133") ?: return null
    if (bytes.isEmpty()) return null
    return bytes[0].takeIf { it in 60..115 }
  }

  fun parseControlModuleVoltage0142(raw: String): Float? {
    val bytes = extractPidPayloadBytes(raw, "4142") ?: return null
    if (bytes.size < 2) return null
    val v = ((bytes[0] * 256) + bytes[1]) / 1000f
    return ((v * 100f).roundToInt() / 100f).takeIf { it in 5f..20f }
  }

  /**
   * Decodes Mode 03 ("43 ...") or Mode 07 ("47 ...") DTC frames into OBD-II codes like P0105, P1391.
   */
  fun parseDtcCodes(raw: String, expectedModeHex: String = "43"): List<String> {
    val result = linkedSetOf<String>()
    val modeUpper = expectedModeHex.uppercase()

    for (line in cleanResponseLines(raw)) {
      if (isNoDataOrError(line)) continue
      val compact = line.uppercase().replace(Regex("""[^0-9A-F]"""), "")
      val modeIndex = compact.indexOf(modeUpper)
      if (modeIndex < 0) continue

      var payload = compact.substring(modeIndex + modeUpper.length)
      if (payload.length % 4 == 2 && payload.length >= 6) {
        payload = payload.substring(2)
      }

      var i = 0
      while (i + 4 <= payload.length) {
        val highByte = payload.substring(i, i + 2).toIntOrNull(16) ?: break
        val lowByte = payload.substring(i + 2, i + 4).toIntOrNull(16) ?: break
        i += 4
        if (highByte == 0 && lowByte == 0) continue
        result += decodeTwoByteDtc(highByte, lowByte)
      }
    }
    return result.toList()
  }

  /**
   * Decodes KWP2000 Service 18 ReadDTCByStatus ("58 <count> <hi><lo><status> ...")
   * commonly used by Bosch EDC MSA 15.6 / KWP ECUs for extended fault memory.
   */
  fun parseKwp18DtcCodes(raw: String): List<String> {
    val result = linkedSetOf<String>()
    for (line in cleanResponseLines(raw)) {
      if (isNoDataOrError(line)) continue
      val compact = line.uppercase().replace(Regex("""[^0-9A-F]"""), "")
      val idx = compact.indexOf("58")
      if (idx < 0) continue
      val after = compact.substring(idx + 2)
      if (after.length < 8) continue
      val count = after.substring(0, 2).toIntOrNull(16) ?: continue
      if (count == 0) continue
      val dtcBytes = after.substring(2)
      var i = 0
      var parsed = 0
      while (i + 6 <= dtcBytes.length && parsed < count) {
        val hi = dtcBytes.substring(i, i + 2).toIntOrNull(16) ?: break
        val lo = dtcBytes.substring(i + 2, i + 4).toIntOrNull(16) ?: break
        i += 6 // 2 bytes DTC + 1 byte KWP fault status
        parsed++
        if (hi == 0 && lo == 0) continue
        result += decodeTwoByteDtc(hi, lo)
      }
    }
    return result.toList()
  }

  fun decodeTwoByteDtc(highByte: Int, lowByte: Int): String {
    val systemChar =
      when ((highByte ushr 6) and 0x03) {
        0 -> 'P'
        1 -> 'C'
        2 -> 'B'
        else -> 'U'
      }
    val d1 = (highByte ushr 4) and 0x03
    val d2 = highByte and 0x0F
    val d3 = (lowByte ushr 4) and 0x0F
    val d4 = lowByte and 0x0F
    return "$systemChar$d1${d2.toString(16).uppercase()}${d3.toString(16).uppercase()}${d4.toString(16).uppercase()}"
  }
}
