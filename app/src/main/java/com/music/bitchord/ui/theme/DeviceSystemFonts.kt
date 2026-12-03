package com.music.bitchord.ui.theme

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.StandardCharsets

/**
 * One usable typeface family discovered in the device's system font directories.
 * [weightPaths] maps an OpenType weight class (e.g. 400, 500, 700) to a readable font file path.
 */
data class DeviceFontFamily(
    val displayName: String,
    val weightPaths: Map<Int, String>,
) {
    val primaryPath: String
        get() = weightPaths[400] ?: weightPaths.entries.minByOrNull { kotlin.math.abs(it.key - 400) }?.value.orEmpty()
}

internal data class ParsedFontMeta(
    val familyName: String,
    val subfamilyName: String,
    val weightClass: Int,
    val isItalic: Boolean,
    val supportsLatin: Boolean,
    val isCollection: Boolean,
)

object DeviceSystemFonts {
    private val SYSTEM_FONT_DIRS = listOf(
        "/system/fonts",
        "/product/fonts",
        "/system_ext/fonts",
        "/vendor/fonts",
    )

    private val EXCLUDED_NAME_SUBSTRINGS = listOf(
        "emoji",
        "symbol",
        "math",
        "clock",
        "lastresort",
        "fallback",
        "notocolor",
        "notoserifcjk",
        "notosanscjk",
        "androidemoji",
    )

    @Volatile
    private var cachedFamilies: List<DeviceFontFamily>? = null
    val catalogVersion = kotlinx.coroutines.flow.MutableStateFlow(0)

    fun cachedSnapshot(): List<DeviceFontFamily>? = cachedFamilies

    suspend fun discover(forceRefresh: Boolean = false): List<DeviceFontFamily> {
        if (!forceRefresh) {
            cachedFamilies?.let { return it }
        }
        val scanned = withContext(Dispatchers.IO) {
            scanDirectories(SYSTEM_FONT_DIRS.map(::File))
        }
        cachedFamilies = scanned
        catalogVersion.value += 1
        return scanned
    }

    internal fun scanDirectories(dirs: List<File>): List<DeviceFontFamily> {
        val grouped = linkedMapOf<String, MutableMap<Int, String>>()
        val seenFiles = hashSetOf<String>()

        for (dir in dirs) {
            if (!dir.isDirectory || !dir.canRead()) continue
            val files = dir.listFiles() ?: continue
            for (file in files) {
                if (!file.isFile || !file.canRead()) continue
                val ext = file.extension.lowercase()
                if (ext !in setOf("ttf", "otf", "ttc")) continue
                val canonical = runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
                if (!seenFiles.add(canonical)) continue

                val meta = runCatching {
                    RandomAccessFile(file, "r").use { raf -> parseSfntMetadata(raf, file.name) }
                }.getOrNull() ?: continue

                if (!meta.supportsLatin) continue
                // Skip pure italic/oblique cuts unless no upright weights exist; prevents weird slanted UI text.
                val cleanName = meta.familyName.trim()
                if (cleanName.isBlank()) continue
                val lower = cleanName.lowercase()
                if (EXCLUDED_NAME_SUBSTRINGS.any { lower.contains(it) }) continue

                val weights = grouped.getOrPut(cleanName) { linkedMapOf() }
                val existing = weights[meta.weightClass]
                if (existing == null || !meta.isItalic) {
                    // Only overwrite an existing weight if it was italic and this candidate is upright.
                    if (existing == null || existing.lowercase().contains("italic")) {
                        weights[meta.weightClass] = canonical
                    }
                }
            }
        }

        return grouped.entries
            .map { (name, weights) -> DeviceFontFamily(name, weights.toSortedMap()) }
            .filter { it.primaryPath.isNotEmpty() }
            .sortedBy { it.displayName.lowercase() }
    }

    fun resolveForPath(path: String?): FontFamily {
        if (path.isNullOrBlank()) return FontFamily.Default
        val match = cachedFamilies?.firstOrNull { fam ->
            fam.weightPaths.values.any { it == path }
        }
        return loadComposeFontFamily(family = match, fallbackPath = path)
    }

    fun loadComposeFontFamily(
        family: DeviceFontFamily? = null,
        fallbackPath: String? = null,
    ): FontFamily {
        if (family != null && family.weightPaths.isNotEmpty()) {
            val nonTtc = family.weightPaths.entries.filter {
                !it.value.endsWith(".ttc", ignoreCase = true)
            }
            if (nonTtc.isNotEmpty()) {
                val fonts = nonTtc.mapNotNull { (weight, path) ->
                    val f = File(path)
                    if (!f.canRead()) null else Font(f, FontWeight(weight.coerceIn(100, 900)))
                }
                if (fonts.isNotEmpty()) {
                    return runCatching { FontFamily(fonts) }.getOrElse { FontFamily.Default }
                }
            }
            val primary = File(family.primaryPath)
            if (primary.canRead()) {
                return runCatching { FontFamily(Typeface.createFromFile(primary)) }
                    .getOrElse { FontFamily.Default }
            }
        }

        if (!fallbackPath.isNullOrBlank()) {
            val file = File(fallbackPath)
            if (file.canRead()) {
                return runCatching {
                    if (file.extension.equals("ttc", ignoreCase = true)) {
                        FontFamily(Typeface.createFromFile(file))
                    } else {
                        FontFamily(Font(file, FontWeight.W400))
                    }
                }.getOrElse { FontFamily.Default }
            }
        }
        return FontFamily.Default
    }

    fun familyNameForPath(path: String): String? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.isFile || !file.canRead()) return null
        return runCatching {
            RandomAccessFile(file, "r").use { raf -> parseSfntMetadata(raf, file.name)?.familyName }
        }.getOrNull()
    }

    internal fun parseSfntMetadata(raf: RandomAccessFile, fileName: String): ParsedFontMeta? {
        val len = raf.length()
        if (len < 16L) return null

        raf.seek(0L)
        val tag = raf.readInt()
        val isCollection = tag == 0x74746366 // 'ttcf'
        val sfntOffset: Long = if (isCollection) {
            if (len < 16L) return null
            raf.skipBytes(4) // ttc version
            val numFonts = raf.readInt()
            if (numFonts <= 0) return null
            raf.readInt().toLong() and 0xFFFFFFFFL
        } else {
            0L
        }

        if (sfntOffset + 12L > len) return null
        raf.seek(sfntOffset)
        val sfntVer = raf.readInt()
        val validSfnt = sfntVer == 0x00010000 ||
            sfntVer == 0x4F54544F || // 'OTTO'
            sfntVer == 0x74727565 // 'true'
        if (!validSfnt) return null

        val numTables = raf.readUnsignedShort().coerceAtMost(64)
        raf.skipBytes(6) // searchRange, entrySelector, rangeShift

        var nameOffset = -1L
        var nameLength = 0
        var os2Offset = -1L
        var os2Length = 0
        var cmapOffset = -1L
        var cmapLength = 0

        for (i in 0 until numTables) {
            if (sfntOffset + 12L + (i + 1) * 16L > len) break
            val tableTag = raf.readInt()
            raf.skipBytes(4) // checksum
            val off = raf.readInt().toLong() and 0xFFFFFFFFL
            val tLen = raf.readInt()
            when (tableTag) {
                0x6E616D65 -> { // 'name'
                    nameOffset = off
                    nameLength = tLen
                }
                0x4F532F32 -> { // 'OS/2'
                    os2Offset = off
                    os2Length = tLen
                }
                0x636D6170 -> { // 'cmap'
                    cmapOffset = off
                    cmapLength = tLen
                }
            }
        }

        val names = if (nameOffset >= 0 && nameLength in 6..512_000 && nameOffset + nameLength <= len) {
            val bytes = ByteArray(nameLength)
            raf.seek(nameOffset)
            raf.readFully(bytes)
            parseNameTable(bytes)
        } else {
            emptyMap()
        }

        val family = (names[16] ?: names[1])
            ?.takeIf { it.isNotBlank() }
            ?: fileName.substringBeforeLast('.').replace('-', ' ').replace('_', ' ')
        val subfamily = names[17] ?: names[2] ?: ""

        var weightClass = inferWeightFromName("$subfamily $fileName")
        var isItalic = subfamily.contains("italic", ignoreCase = true) ||
            subfamily.contains("oblique", ignoreCase = true) ||
            fileName.contains("italic", ignoreCase = true)

        if (os2Offset >= 0 && os2Length >= 8 && os2Offset + os2Length <= len) {
            val readLen = os2Length.coerceAtMost(96)
            val os2 = ByteArray(readLen)
            raf.seek(os2Offset)
            raf.readFully(os2)
            val parsedWeight = readUInt16(os2, 4)
            if (parsedWeight in 100..1000) {
                weightClass = parsedWeight
            }
            if (readLen >= 64) {
                val fsSelection = readUInt16(os2, 62)
                if ((fsSelection and 0x0001) != 0) isItalic = true
            }
        }

        val supportsLatin = if (cmapOffset >= 0 && cmapLength in 4..512_000 && cmapOffset + cmapLength <= len) {
            val cmap = ByteArray(cmapLength)
            raf.seek(cmapOffset)
            raf.readFully(cmap)
            cmapSupportsBasicLatin(cmap)
        } else {
            // If cmap is unusually huge (>512KB), skip it unless name heuristics mark it non-Latin/fallback
            !EXCLUDED_NAME_SUBSTRINGS.any { family.lowercase().contains(it) }
        }

        return ParsedFontMeta(
            familyName = family,
            subfamilyName = subfamily,
            weightClass = weightClass,
            isItalic = isItalic,
            supportsLatin = supportsLatin,
            isCollection = isCollection,
        )
    }

    internal fun parseNameTable(bytes: ByteArray): Map<Int, String> {
        if (bytes.size < 6) return emptyMap()
        val count = readUInt16(bytes, 2)
        val stringOffset = readUInt16(bytes, 4)
        if (stringOffset > bytes.size) return emptyMap()

        val bestScore = mutableMapOf<Int, Int>()
        val result = mutableMapOf<Int, String>()

        val maxCount = count.coerceAtMost((bytes.size - 6) / 12)
        for (i in 0 until maxCount) {
            val rec = 6 + i * 12
            val platformId = readUInt16(bytes, rec)
            val encodingId = readUInt16(bytes, rec + 2)
            val languageId = readUInt16(bytes, rec + 4)
            val nameId = readUInt16(bytes, rec + 6)
            val strLen = readUInt16(bytes, rec + 8)
            val strOff = stringOffset + readUInt16(bytes, rec + 10)
            if (nameId !in setOf(1, 2, 16, 17)) continue
            if (strLen <= 0 || strOff + strLen > bytes.size) continue

            val (decoded, score) = when {
                platformId == 3 -> {
                    val s = String(bytes, strOff, strLen, StandardCharsets.UTF_16BE)
                    s to (if (languageId == 0x0409) 100 else 50)
                }
                platformId == 0 -> {
                    val s = String(bytes, strOff, strLen, StandardCharsets.UTF_16BE)
                    s to 75
                }
                platformId == 1 && encodingId == 0 -> {
                    val s = String(bytes, strOff, strLen, StandardCharsets.ISO_8859_1)
                    s to (if (languageId == 0) 40 else 20)
                }
                else -> continue
            }

            val trimmed = decoded.trim().replace("\u0000", "")
            if (trimmed.isNotEmpty() && score > (bestScore[nameId] ?: -1)) {
                bestScore[nameId] = score
                result[nameId] = trimmed
            }
        }
        return result
    }

    private fun cmapSupportsBasicLatin(cmap: ByteArray): Boolean {
        if (cmap.size < 4) return false
        val numTables = readUInt16(cmap, 2).coerceAtMost((cmap.size - 4) / 8)
        for (i in 0 until numTables) {
            val rec = 4 + i * 8
            val subOff = readUInt32(cmap, rec + 4).toInt()
            if (subOff < 0 || subOff + 4 > cmap.size) continue
            val fmt = readUInt16(cmap, subOff)
            if (fmt == 4 && cmapFormat4Contains(cmap, subOff, 'A'.code) && cmapFormat4Contains(cmap, subOff, 'a'.code)) {
                return true
            }
            if (fmt == 12 && cmapFormat12Contains(cmap, subOff, 'A'.code) && cmapFormat12Contains(cmap, subOff, 'a'.code)) {
                return true
            }
        }
        return false
    }

    private fun cmapFormat4Contains(cmap: ByteArray, off: Int, cp: Int): Boolean {
        if (off + 14 > cmap.size) return false
        val segCount = readUInt16(cmap, off + 6) / 2
        val endCodes = off + 14
        val startCodes = endCodes + segCount * 2 + 2
        if (startCodes + segCount * 2 > cmap.size) return false
        for (s in 0 until segCount) {
            val end = readUInt16(cmap, endCodes + s * 2)
            if (end >= cp) {
                val start = readUInt16(cmap, startCodes + s * 2)
                return cp in start..end
            }
        }
        return false
    }

    private fun cmapFormat12Contains(cmap: ByteArray, off: Int, cp: Int): Boolean {
        if (off + 16 > cmap.size) return false
        val numGroups = readUInt32(cmap, off + 12).toInt().coerceAtMost(4096)
        val groupsStart = off + 16
        if (groupsStart + numGroups * 12 > cmap.size) return false
        for (g in 0 until numGroups) {
            val p = groupsStart + g * 12
            val start = readUInt32(cmap, p).toInt()
            val end = readUInt32(cmap, p + 4).toInt()
            if (cp in start..end) return true
            if (start > cp) break
        }
        return false
    }

    private fun inferWeightFromName(text: String): Int {
        val lower = text.lowercase()
        return when {
            "thin" in lower || "hairline" in lower -> 100
            "extralight" in lower || "ultralight" in lower -> 200
            "light" in lower -> 300
            "medium" in lower -> 500
            "semibold" in lower || "demibold" in lower -> 600
            "extrabold" in lower || "ultrabold" in lower -> 800
            "black" in lower || "heavy" in lower -> 900
            "bold" in lower -> 700
            else -> 400
        }
    }

    private fun readUInt16(b: ByteArray, offset: Int): Int =
        ((b[offset].toInt() and 0xFF) shl 8) or (b[offset + 1].toInt() and 0xFF)

    private fun readUInt32(b: ByteArray, offset: Int): Long =
        ((b[offset].toLong() and 0xFF) shl 24) or
            ((b[offset + 1].toLong() and 0xFF) shl 16) or
            ((b[offset + 2].toLong() and 0xFF) shl 8) or
            (b[offset + 3].toLong() and 0xFF)
}
