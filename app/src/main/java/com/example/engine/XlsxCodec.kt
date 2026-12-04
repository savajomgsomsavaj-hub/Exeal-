package com.example.engine

import android.util.Xml
import com.example.model.CellAddress
import com.example.model.CellData
import com.example.model.MergedRegion
import com.example.model.SheetData
import com.example.model.Workbook
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object XlsxCodec {

    fun importXlsx(inputStream: InputStream, fallbackName: String): List<SheetData> {
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val rels = entries["xl/_rels/workbook.xml.rels"]?.let { parseWorkbookRels(it) } ?: emptyMap()
        val sheetDefs = entries["xl/workbook.xml"]?.let { parseWorkbookSheets(it, rels) } ?: emptyList()

        if (sheetDefs.isEmpty()) {
            val firstSheetBytes = entries.entries
                .filter { it.key.startsWith("xl/worksheets/sheet") && it.key.endsWith(".xml") }
                .sortedBy { it.key }
                .firstOrNull()?.value ?: return listOf(
                SheetData(id = UUID.randomUUID().toString(), name = fallbackName.ifBlank { "Sheet1" })
            )
            return listOf(parseWorksheet(firstSheetBytes, fallbackName.ifBlank { "Sheet1" }, sharedStrings))
        }

        return sheetDefs.mapIndexed { idx, (name, targetPath) ->
            val normalizedPath = when {
                targetPath.startsWith("/xl/") -> targetPath.removePrefix("/")
                targetPath.startsWith("xl/") -> targetPath
                else -> "xl/$targetPath"
            }
            val bytes = entries[normalizedPath] ?: entries["xl/worksheets/sheet${idx + 1}.xml"]
            if (bytes != null) {
                parseWorksheet(bytes, name, sharedStrings)
            } else {
                SheetData(id = UUID.randomUUID().toString(), name = name)
            }
        }
    }

    fun exportXlsx(workbook: Workbook, outputStream: OutputStream) {
        val sheets = workbook.sheets.ifEmpty {
            listOf(SheetData(id = UUID.randomUUID().toString(), name = "Sheet1"))
        }

        ZipOutputStream(outputStream).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", buildContentTypesXml(sheets.size))
            writeZipEntry(zos, "_rels/.rels", buildRootRelsXml())
            writeZipEntry(zos, "xl/workbook.xml", buildWorkbookXml(sheets, workbook.namedRanges))
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            writeZipEntry(zos, "xl/styles.xml", buildStylesXml())

            sheets.forEachIndexed { idx, sheet ->
                writeZipEntry(zos, "xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(sheet))
            }
        }
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(StandardCharsets.UTF_8))
        zos.closeEntry()
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = ArrayList<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var inSi = false
        var inT = false
        val sb = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { inSi = true; sb.setLength(0) }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) sb.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> { list.add(sb.toString()); inSi = false }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorkbookRels(bytes: ByteArray): Map<String, String> {
        val map = HashMap<String, String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                if (!id.isNullOrEmpty() && !target.isNullOrEmpty()) map[id] = target
            }
            event = parser.next()
        }
        return map
    }

    private fun parseWorkbookSheets(bytes: ByteArray, rels: Map<String, String>): List<Pair<String, String>> {
        val list = ArrayList<Pair<String, String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                val name = parser.getAttributeValue(null, "name") ?: "Sheet${list.size + 1}"
                val relId = parser.getAttributeValue(null, "r:id") ?: parser.getAttributeValue(null, "id")
                val target = rels[relId] ?: "worksheets/sheet${list.size + 1}.xml"
                list.add(name to target)
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheet(
        bytes: ByteArray,
        sheetName: String,
        sharedStrings: List<String>
    ): SheetData {
        val cells = HashMap<String, CellData>()
        val merges = ArrayList<MergedRegion>()
        var frozenRows = 0
        var frozenCols = 0
        var maxRow = 0
        var maxCol = 0

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentRef: String? = null
        var currentType: String? = null
        var inV = false
        var inF = false
        var inT = false
        val vBuf = StringBuilder()
        val fBuf = StringBuilder()
        val tBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "pane" -> {
                            frozenCols = parser.getAttributeValue(null, "xSplit")?.toIntOrNull() ?: frozenCols
                            frozenRows = parser.getAttributeValue(null, "ySplit")?.toIntOrNull() ?: frozenRows
                        }
                        "mergeCell" -> {
                            val ref = parser.getAttributeValue(null, "ref")
                            val parts = ref?.split(":")
                            if (parts != null && parts.size == 2) {
                                val s = CellAddress.parseA1(parts[0])
                                val e = CellAddress.parseA1(parts[1])
                                if (s != null && e != null) {
                                    merges.add(MergedRegion(s.row, s.col, e.row, e.col))
                                }
                            }
                        }
                        "c" -> {
                            currentRef = parser.getAttributeValue(null, "r")
                            currentType = parser.getAttributeValue(null, "t")
                            vBuf.setLength(0); fBuf.setLength(0); tBuf.setLength(0)
                        }
                        "v" -> inV = true
                        "f" -> inF = true
                        "t" -> inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    when {
                        inV -> vBuf.append(parser.text)
                        inF -> fBuf.append(parser.text)
                        inT -> tBuf.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inV = false
                        "f" -> inF = false
                        "t" -> inT = false
                        "c" -> {
                            val addr = currentRef?.let { CellAddress.parseA1(it) }
                            if (addr != null) {
                                if (addr.row > maxRow) maxRow = addr.row
                                if (addr.col > maxCol) maxCol = addr.col

                                val formulaStr = fBuf.toString().trim()
                                val rawValue = when {
                                    formulaStr.isNotEmpty() -> if (formulaStr.startsWith("=")) formulaStr else "=$formulaStr"
                                    currentType == "s" -> {
                                        val idx = vBuf.toString().trim().toIntOrNull()
                                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                                    }
                                    currentType == "inlineStr" -> tBuf.toString()
                                    currentType == "b" -> if (vBuf.toString().trim() == "1") "TRUE" else "FALSE"
                                    else -> vBuf.toString()
                                }

                                if (rawValue.isNotEmpty()) {
                                    cells[addr.key] = CellData(
                                        rawInput = rawValue,
                                        computedValue = if (rawValue.startsWith("=")) vBuf.toString() else rawValue,
                                        isFormula = rawValue.startsWith("="),
                                        isBold = addr.row == 0
                                    )
                                }
                            }
                            currentRef = null
                            currentType = null
                        }
                    }
                }
            }
            event = parser.next()
        }

        return SheetData(
            id = UUID.randomUUID().toString(),
            name = sheetName,
            rowCount = maxOf(40, maxRow + 15),
            colCount = maxOf(14, maxCol + 4),
            cells = cells,
            mergedRegions = merges,
            frozenRows = frozenRows,
            frozenCols = frozenCols
        )
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("""</Types>""")
    }

    private fun buildRootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun buildWorkbookXml(sheets: List<SheetData>, namedRanges: Map<String, String>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheets>""")
        sheets.forEachIndexed { idx, sheet ->
            append("""<sheet name="${escapeXml(sheet.name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("""</sheets>""")
        if (namedRanges.isNotEmpty()) {
            append("""<definedNames>""")
            namedRanges.forEach { (name, ref) ->
                append("""<definedName name="${escapeXml(name)}">${escapeXml(ref)}</definedName>""")
            }
            append("""</definedNames>""")
        }
        append("""</workbook>""")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""</Relationships>""")
    }

    private fun buildStylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            """<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>""" +
            """<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFE7F5EC"/></patternFill></fill></fills>""" +
            """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
            """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
            """<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="1" borderId="0" xfId="0" applyFont="1" applyFill="1"/></cellXfs>""" +
            """</styleSheet>"""

    private fun buildWorksheetXml(sheet: SheetData): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        if (sheet.frozenRows > 0 || sheet.frozenCols > 0) {
            val topLeft = CellAddress(sheet.frozenRows, sheet.frozenCols).toA1()
            append("""<sheetViews><sheetView workbookViewId="0">""")
            append("""<pane xSplit="${sheet.frozenCols}" ySplit="${sheet.frozenRows}" topLeftCell="$topLeft" activePane="bottomRight" state="frozen"/>""")
            append("""</sheetView></sheetViews>""")
        }
        append("""<sheetData>""")

        val byRow = sheet.cells.entries
            .mapNotNull { (key, cell) ->
                if (cell.rawInput.isEmpty()) null
                else CellAddress.fromKey(key)?.let { addr -> addr to cell }
            }
            .groupBy { it.first.row }
            .toSortedMap()

        for ((rowIdx, entries) in byRow) {
            val rNum = rowIdx + 1
            append("""<row r="$rNum">""")
            for ((addr, cell) in entries.sortedBy { it.first.col }) {
                val ref = addr.toA1()
                val styleAttr = if (cell.effectiveBold) """ s="1"""" else ""
                if (cell.rawInput.startsWith("=")) {
                    val fText = escapeXml(cell.rawInput.removePrefix("="))
                    val numVal = cell.numericValue
                    append("""<c r="$ref"$styleAttr><f>$fText</f>""")
                    if (numVal != null && numVal.isFinite()) {
                        append("""<v>$numVal</v>""")
                    }
                    append("""</c>""")
                } else {
                    val num = cell.numericValue
                    if (num != null && num.isFinite() && cell.rawInput.trim().toDoubleOrNull() != null) {
                        append("""<c r="$ref"$styleAttr><v>$num</v></c>""")
                    } else {
                        append("""<c r="$ref" t="inlineStr"$styleAttr><is><t>${escapeXml(cell.rawInput)}</t></is></c>""")
                    }
                }
            }
            append("""</row>""")
        }

        append("""</sheetData>""")
        if (sheet.mergedRegions.isNotEmpty()) {
            append("""<mergeCells count="${sheet.mergedRegions.size}">""")
            for (m in sheet.mergedRegions) {
                val s = CellAddress(m.startRow, m.startCol).toA1()
                val e = CellAddress(m.endRow, m.endCol).toA1()
                append("""<mergeCell ref="$s:$e"/>""")
            }
            append("""</mergeCells>""")
        }
        append("""</worksheet>""")
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
