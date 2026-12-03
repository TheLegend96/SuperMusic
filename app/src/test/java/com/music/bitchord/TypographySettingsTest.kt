package com.music.bitchord

import androidx.compose.ui.text.font.FontFamily
import com.music.bitchord.data.settings.FontTrackingMode
import com.music.bitchord.data.settings.HeaderWeightMode
import com.music.bitchord.ui.theme.DeviceSystemFonts
import com.music.bitchord.ui.theme.buildVibeTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.charset.StandardCharsets

class TypographySettingsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun parseNameTable_prefersTypographicFamilyId16() {
        val table = buildNameTable(
            mapOf(
                1 to "Old Family",
                2 to "Regular",
                16 to "Pixel Studio",
                17 to "Medium",
            ),
        )
        val parsed = DeviceSystemFonts.parseNameTable(table)
        assertEquals("Pixel Studio", parsed[16])
        assertEquals("Old Family", parsed[1])
        assertEquals("Medium", parsed[17])
    }

    @Test
    fun scanDirectories_groupsWeightsAndSkipsNonLatinFonts() {
        val dir = tempFolder.newFolder("sysfonts")
        File(dir, "TestSans-Regular.ttf").writeBytes(
            buildMinimalTtf(family = "Test Sans", weight = 400, startChar = 'A'.code, endChar = 'z'.code),
        )
        File(dir, "TestSans-Bold.ttf").writeBytes(
            buildMinimalTtf(family = "Test Sans", weight = 700, startChar = 'A'.code, endChar = 'z'.code),
        )
        File(dir, "SymbolOnly.ttf").writeBytes(
            buildMinimalTtf(family = "Symbol Icons", weight = 400, startChar = 0xE000, endChar = 0xE0FF),
        )

        val discovered = DeviceSystemFonts.scanDirectories(listOf(dir))
        assertEquals(1, discovered.size)
        val fam = discovered.single()
        assertEquals("Test Sans", fam.displayName)
        assertTrue(fam.weightPaths.containsKey(400))
        assertTrue(fam.weightPaths.containsKey(700))
    }

    @Test
    fun buildVibeTypography_separatesHeadersAndAppliesScaleTrackingAndWeight() {
        val body = FontFamily.SansSerif
        val header = FontFamily.Serif

        val typo = buildVibeTypography(
            bodyFontFamily = body,
            headerFontFamily = header,
            fontScale = 1.10f,
            trackingMode = FontTrackingMode.AIRY,
            headerWeightMode = HeaderWeightMode.PUNCHY,
        )
        assertEquals(header, typo.displayLarge.fontFamily)
        assertEquals(header, typo.headlineMedium.fontFamily)
        assertEquals(header, typo.titleLarge.fontFamily)
        assertEquals(body, typo.bodyLarge.fontFamily)
        assertEquals(body, typo.titleMedium.fontFamily)
        assertEquals(body, typo.labelMedium.fontFamily)

        assertTrue(typo.bodyLarge.fontSize.value > 16f)
        val baseTypo = buildVibeTypography(bodyFontFamily = body, headerFontFamily = header)
        assertTrue(typo.bodyLarge.letterSpacing.value > baseTypo.bodyLarge.letterSpacing.value)
        assertTrue(typo.headlineMedium.fontWeight!!.weight > baseTypo.headlineMedium.fontWeight!!.weight)
        assertEquals(baseTypo.bodyLarge.fontWeight, typo.bodyLarge.fontWeight)
        assertNotEquals(typo.headlineMedium.fontFamily, typo.bodyMedium.fontFamily)
    }

    private fun buildNameTable(entries: Map<Int, String>): ByteArray {
        val strOut = ByteArrayOutputStream()
        val recOut = ByteArrayOutputStream()
        val recDos = DataOutputStream(recOut)
        for ((nameId, text) in entries) {
            val bytes = text.toByteArray(StandardCharsets.UTF_16BE)
            val off = strOut.size()
            strOut.write(bytes)
            recDos.writeShort(3) // Windows
            recDos.writeShort(1) // Unicode BMP
            recDos.writeShort(0x0409) // English US
            recDos.writeShort(nameId)
            recDos.writeShort(bytes.size)
            recDos.writeShort(off)
        }
        val records = recOut.toByteArray()
        val strings = strOut.toByteArray()
        val headerOut = ByteArrayOutputStream()
        val dos = DataOutputStream(headerOut)
        dos.writeShort(0) // format
        dos.writeShort(entries.size)
        dos.writeShort(6 + records.size)
        dos.write(records)
        dos.write(strings)
        return headerOut.toByteArray()
    }

    private fun buildMinimalTtf(family: String, weight: Int, startChar: Int, endChar: Int): ByteArray {
        val nameBytes = buildNameTable(mapOf(16 to family, 2 to "Regular"))
        val os2Out = ByteArray(68)
        os2Out[4] = ((weight ushr 8) and 0xFF).toByte()
        os2Out[5] = (weight and 0xFF).toByte()

        // Minimal cmap with format 4 single segment (+ sentinel 0xFFFF)
        val cmapOut = ByteArrayOutputStream()
        val cd = DataOutputStream(cmapOut)
        cd.writeShort(0) // version
        cd.writeShort(1) // numTables
        cd.writeShort(3) // platformID
        cd.writeShort(1) // encodingID
        cd.writeInt(12)  // offset
        // Format 4 subtable at offset 12 (segCount = 2 -> segCountX2 = 4)
        cd.writeShort(4)  // format
        cd.writeShort(32) // length
        cd.writeShort(0)  // language
        cd.writeShort(4)  // segCountX2 = 2 * 2
        cd.writeShort(4)  // searchRange
        cd.writeShort(1)  // entrySelector
        cd.writeShort(0)  // rangeShift
        cd.writeShort(endChar)
        cd.writeShort(0xFFFF)
        cd.writeShort(0) // reservedPad
        cd.writeShort(startChar)
        cd.writeShort(0xFFFF)
        cd.writeShort(0) // idDelta 0
        cd.writeShort(1) // idDelta sentinel
        cd.writeShort(0) // idRangeOffset 0
        cd.writeShort(0) // idRangeOffset sentinel
        val cmapBytes = cmapOut.toByteArray()

        val tables = listOf(
            "OS/2" to os2Out,
            "cmap" to cmapBytes,
            "name" to nameBytes,
        ).sortedBy { it.first }

        val dirOffset = 12 + tables.size * 16
        val body = ByteArrayOutputStream()
        val header = ByteArrayOutputStream()
        val hd = DataOutputStream(header)
        hd.writeInt(0x00010000)
        hd.writeShort(tables.size)
        hd.writeShort(32)
        hd.writeShort(1)
        hd.writeShort(16)

        for ((tag, tBytes) in tables) {
            val tableOff = dirOffset + body.size()
            hd.writeBytes(tag)
            hd.writeInt(0) // checksum
            hd.writeInt(tableOff)
            hd.writeInt(tBytes.size)
            body.write(tBytes)
        }
        return header.toByteArray() + body.toByteArray()
    }
}
