package com.example.engine

import android.util.Xml
import com.example.model.CellData
import com.example.model.SheetData
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * Imports compatible .xls formats:
 * 1) Excel 2003 XML SpreadsheetML (.xls)
 * 2) Tab-delimited or CSV files saved with .xls extension
 * Binary BIFF8 (.xls OLE2 magic D0 CF 11 E0) is explicitly detected with a clear user message.
 */
object XlsCodec {

    fun importXls(inputStream: InputStream, fallbackName: String): List<SheetData> {
        val bytes = inputStream.readBytes()
        if (bytes.size >= 8 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()
        ) {
            throw UnsupportedOperationException(
                "Legacy binary BIFF8 .xls files are not supported offline. Save as .xlsx or .csv in Excel and import again."
            )
        }

        val text = bytes.toString(StandardCharsets.UTF_8).trimStart('\uFEFF', ' ', '\r', '\n', '\t')
        if (text.contains("<Workbook", ignoreCase = true) && text.contains("<Worksheet", ignoreCase = true)) {
            return parseSpreadsheetMl2003(bytes, fallbackName)
        }

        // Tab-separated or CSV content saved with .xls extension
        val normalized = if (text.contains('\t') && !text.contains(',')) {
            text.replace('\t', ',')
        } else {
            text
        }
        return listOf(
            CsvCodec.parseCsv(
                ByteArrayInputStream(normalized.toByteArray(StandardCharsets.UTF_8)),
                fallbackName
            )
        )
    }

    private fun parseSpreadsheetMl2003(bytes: ByteArray, fallbackName: String): List<SheetData> {
        val sheets = ArrayList<SheetData>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentSheetName = fallbackName.ifBlank { "Sheet1" }
        var currentCells = HashMap<String, CellData>()
        var rowIdx = -1
        var colIdx = -1
        var inData = false
        var currentFormula: String? = null
        val dataBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name.substringAfter(':')) {
                        "Worksheet" -> {
                            currentSheetName = parser.getAttributeValue(null, "ss:Name")
                                ?: parser.getAttributeValue(null, "Name")
                                ?: "Sheet${sheets.size + 1}"
                            currentCells = HashMap()
                            rowIdx = -1
                        }
                        "Row" -> {
                            val explicitIdx = parser.getAttributeValue(null, "ss:Index")?.toIntOrNull()
                            rowIdx = if (explicitIdx != null) explicitIdx - 1 else rowIdx + 1
                            colIdx = -1
                        }
                        "Cell" -> {
                            val explicitCol = parser.getAttributeValue(null, "ss:Index")?.toIntOrNull()
                            colIdx = if (explicitCol != null) explicitCol - 1 else colIdx + 1
                            currentFormula = parser.getAttributeValue(null, "ss:Formula")
                        }
                        "Data" -> {
                            inData = true
                            dataBuf.setLength(0)
                        }
                    }
                }
                XmlPullParser.TEXT -> if (inData) dataBuf.append(parser.text)
                XmlPullParser.END_TAG -> {
                    when (parser.name.substringAfter(':')) {
                        "Data" -> inData = false
                        "Cell" -> {
                            if (rowIdx >= 0 && colIdx >= 0) {
                                val raw = currentFormula?.let {
                                    if (it.startsWith("=")) it else "=$it"
                                } ?: dataBuf.toString()
                                if (raw.isNotEmpty()) {
                                    currentCells["$rowIdx,$colIdx"] = CellData(
                                        rawInput = raw,
                                        computedValue = dataBuf.toString(),
                                        isFormula = raw.startsWith("="),
                                        isBold = rowIdx == 0
                                    )
                                }
                            }
                            currentFormula = null
                            dataBuf.setLength(0)
                        }
                        "Worksheet" -> {
                            sheets.add(
                                SheetData(
                                    id = UUID.randomUUID().toString(),
                                    name = currentSheetName,
                                    rowCount = maxOf(40, rowIdx + 15),
                                    colCount = maxOf(14, 14),
                                    cells = currentCells
                                )
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }

        return sheets.ifEmpty {
            listOf(SheetData(id = UUID.randomUUID().toString(), name = fallbackName.ifBlank { "Sheet1" }))
        }
    }
}
