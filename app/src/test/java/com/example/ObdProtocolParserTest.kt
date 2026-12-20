package com.example

import com.example.obd.DtcDatabase
import com.example.obd.DtcStatus
import com.example.obd.ObdProtocolParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObdProtocolParserTest {

  @Test
  fun `parse rpm 010C from ISO 9141-2 response`() {
    val raw = "41 0C 0B B8 \r\r>"
    assertEquals(750, ObdProtocolParser.parseRpm010C(raw))
  }

  @Test
  fun `parse coolant temperature 0105`() {
    val raw = "41 05 82>"
    assertEquals(90, ObdProtocolParser.parseCoolantTemp0105(raw))
  }

  @Test
  fun `parse MAP boost pressure 010B`() {
    val raw = "41 0B 9B>"
    assertEquals(155, ObdProtocolParser.parseMapKpa010B(raw))
  }

  @Test
  fun `parse MAF 0110`() {
    val raw = "41 10 04 B0>"
    assertEquals(12.0f, ObdProtocolParser.parseMaf0110(raw))
  }

  @Test
  fun `parse ATRV battery voltage`() {
    assertEquals(13.9f, ObdProtocolParser.parseVoltage("13.9V\r>"))
    assertEquals(12.4f, ObdProtocolParser.parseVoltage("12.4 V"))
  }

  @Test
  fun `parse supported PIDs bitmask from 0100`() {
    // Bitmask BE 1F A8 13 -> PIDs 01,03,04,05,06,07,0C,0D,0E,0F,10,11,13,15,1C,1F,20
    val raw = "SEARCHING...\r41 00 BE 1F A8 13\r>"
    val pids = ObdProtocolParser.parseSupportedPids(raw, 0x00)
    assertTrue("05" in pids)
    assertTrue("0C" in pids)
    assertTrue("0D" in pids)
    assertTrue("10" in pids)
    assertFalse("02" in pids)
  }

  @Test
  fun `parse monitor status 0101 MIL on and 2 DTCs`() {
    val raw = "41 01 82 07 65 00>"
    val status = ObdProtocolParser.parseMonitorStatus0101(raw)
    assertNotNull(status)
    assertEquals(true, status?.first)
    assertEquals(2, status?.second)
  }

  @Test
  fun `parse Mode 03 and Mode 07 DTC frames`() {
    // 01 05 -> P0105, 13 91 -> P1391, 00 00 -> padding
    val raw03 = "43 01 05 13 91 00 00\r>"
    val codes03 = ObdProtocolParser.parseDtcCodes(raw03, "43")
    assertEquals(listOf("P0105", "P1391"), codes03)

    // 02 35 -> P0235, 16 84 -> P1684
    val raw07 = "47 02 35 16 84 00 00>"
    val codes07 = ObdProtocolParser.parseDtcCodes(raw07, "47")
    assertEquals(listOf("P0235", "P1684"), codes07)
  }

  @Test
  fun `lookup VM 2_5 TD DTC database entry`() {
    val entry = DtcDatabase.lookup("P1391", DtcStatus.STORED)
    assertEquals("P1391", entry.code)
    assertTrue(entry.vm25HintRu?.contains("форсунки №1") == true)
  }

  @Test
  fun `reject 7F negative responses and garbage diesel sensor values`() {
    assertTrue(ObdProtocolParser.isNoDataOrError("7F 01 12>"))
    assertEquals(null, ObdProtocolParser.parseCoolantTemp0105("41 05 FF>"))
    assertEquals(null, ObdProtocolParser.parseRpm010C("41 0C FF FF>"))
  }

  @Test
  fun `parse KWP2000 Mode 18 extended DTC response`() {
    val raw58 = "58 02 01 05 20 13 91 40>"
    assertEquals(listOf("P0105", "P1391"), ObdProtocolParser.parseKwp18DtcCodes(raw58))
  }

  @Test
  fun `search DRB-III key-dance blink codes`() {
    val results = DtcDatabase.search("DRB-54")
    assertEquals(1, results.size)
    assertTrue(results.first().titleRu.contains("54"))
  }

  @Test
  fun `decode real 1998 Dodge Caravan 2_5 TD 0100 bitmask 98 3A 80 10`() {
    val pids = ObdProtocolParser.parseSupportedPids("41 00 98 3A 80 10\r>", 0x00)
    assertEquals(setOf("01", "04", "05", "0B", "0C", "0D", "0F", "11", "1C"), pids)
  }
}
