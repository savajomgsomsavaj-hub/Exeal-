package com.example.engine

import com.example.model.CellData
import com.example.model.SheetData
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID

object CsvCodec {

    fun parseCsv(inputStream: InputStream, sheetName: String): SheetData {
        val rawText = inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            .removePrefix("\uFEFF") // Strip UTF-8 BOM if present

        val rows = parseCsvRecords(rawText)
        val cells = HashMap<String, CellData>()
        var maxCols = 0

        rows.forEachIndexed { r, rowValues ->
            if (rowValues.size > maxCols) maxCols = rowValues.size
            rowValues.forEachIndexed { c, value ->
                if (value.isNotEmpty()) {
                    cells["$r,$c"] = CellData(
                        rawInput = value,
                        computedValue = value,
                        isFormula = value.startsWith("="),
                        isBold = r == 0
                    )
                }
            }
        }

        return SheetData(
            id = UUID.randomUUID().toString(),
            name = sheetName.ifBlank { "Imported CSV" },
            rowCount = maxOf(35, rows.size + 10),
            colCount = maxOf(12, maxCols + 4),
            cells = cells
        )
    }

    fun writeCsv(sheet: SheetData, outputStream: OutputStream) {
        val populatedKeys = sheet.cells.keys.mapNotNull { key ->
            val parts = key.split(",")
            if (parts.size == 2) {
                val r = parts[0].toIntOrNull()
                val c = parts[1].toIntOrNull()
                if (r != null && c != null) r to c else null
            } else null
        }

        val maxRow = populatedKeys.maxOfOrNull { it.first } ?: 0
        val maxCol = populatedKeys.maxOfOrNull { it.second } ?: 0

        outputStream.bufferedWriter(StandardCharsets.UTF_8).use { writer ->
            for (r in 0..maxRow) {
                val line = (0..maxCol).joinToString(",") { c ->
                    val cell = sheet.cells["$r,$c"]
                    escapeCsvField(cell?.computedValue.orEmpty())
                }
                writer.write(line)
                writer.newLine()
            }
        }
    }

    private fun escapeCsvField(field: String): String {
        val needsQuotes = field.contains(',') || field.contains('"') || field.contains('\n') || field.contains('\r')
        return if (needsQuotes) {
            "\"${field.replace("\"", "\"\"")}\""
        } else {
            field
        }
    }

    private fun parseCsvRecords(text: String): List<List<String>> {
        val result = ArrayList<List<String>>()
        var currentRow = ArrayList<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        result.add(currentRow)
                        currentRow = ArrayList()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        result.add(currentRow)
                        currentRow = ArrayList()
                    }
                    else -> currentField.append(ch)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            result.add(currentRow)
        }
        return result
    }
}
