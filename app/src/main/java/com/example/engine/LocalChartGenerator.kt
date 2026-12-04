package com.example.engine

import com.example.model.CellRange
import com.example.model.ChartSpec
import com.example.model.ChartType
import com.example.model.SheetData
import kotlin.math.abs

object LocalChartGenerator {

    fun generateFromSheet(
        sheet: SheetData,
        selectedRange: CellRange?,
        chartType: ChartType = ChartType.BAR
    ): ChartSpec? {
        val minRow: Int
        val maxRow: Int
        val minCol: Int
        val maxCol: Int

        if (selectedRange != null && !selectedRange.isSingleCell) {
            minRow = selectedRange.minRow
            maxRow = selectedRange.maxRow
            minCol = selectedRange.minCol
            maxCol = selectedRange.maxCol
        } else {
            val populated = sheet.cells.entries
                .filter { it.value.rawInput.isNotBlank() }
                .mapNotNull { entry ->
                    val parts = entry.key.split(",")
                    if (parts.size == 2) {
                        val r = parts[0].toIntOrNull()
                        val c = parts[1].toIntOrNull()
                        if (r != null && c != null) r to c else null
                    } else null
                }
            if (populated.isEmpty()) return null
            minRow = populated.minOf { it.first }
            maxRow = populated.maxOf { it.first }
            minCol = populated.minOf { it.second }
            maxCol = populated.maxOf { it.second }
        }

        val numericCols = ArrayList<Int>()
        var labelCol = -1
        for (c in minCol..maxCol) {
            var numCount = 0
            var textCount = 0
            for (r in (minRow + 1)..maxRow) {
                val cell = sheet.cellAt(r, c)
                if (cell.computedValue.isBlank()) continue
                if (cell.numericValue != null) numCount++ else textCount++
            }
            if (numCount > 0) numericCols.add(c)
            if (textCount > 0 && labelCol == -1) labelCol = c
        }

        if (numericCols.isEmpty()) {
            for (c in minCol..maxCol) {
                for (r in minRow..maxRow) {
                    if (sheet.cellAt(r, c).numericValue != null) {
                        numericCols.add(c)
                        break
                    }
                }
            }
        }
        if (numericCols.isEmpty()) return null

        // Pick best value column (prefer last/highest-sum numeric column, or second numeric col for scatter)
        val valueCol = if (chartType == ChartType.SCATTER && numericCols.size >= 2) {
            numericCols[1]
        } else {
            numericCols.maxByOrNull { c ->
                ((minRow + 1)..maxRow).count { r -> sheet.cellAt(r, c).numericValue != null }
            } ?: numericCols.first()
        }

        val xCol = if (chartType == ChartType.SCATTER && numericCols.size >= 2) numericCols[0] else -1

        val distinctLabelCol = (minCol..maxCol).firstOrNull { c ->
            c != valueCol && ((minRow + 1)..maxRow).any { r ->
                val cell = sheet.cellAt(r, c)
                cell.computedValue.isNotBlank() && cell.numericValue == null
            }
        } ?: if (labelCol != -1 && labelCol != valueCol) labelCol else -1

        val headerLabel = sheet.cellAt(minRow, valueCol).computedValue.ifBlank { "Series" }
        val startDataRow = if (sheet.cellAt(minRow, valueCol).numericValue == null && minRow < maxRow) {
            minRow + 1
        } else {
            minRow
        }

        val labels = ArrayList<String>()
        val values = ArrayList<Double>()
        val xValues = ArrayList<Double>()

        for (r in startDataRow..maxRow) {
            if (r in sheet.hiddenRows) continue
            val valCell = sheet.cellAt(r, valueCol)
            val num = valCell.numericValue ?: continue
            val rawLabel = if (distinctLabelCol >= 0) {
                sheet.cellAt(r, distinctLabelCol).computedValue
            } else {
                "Row ${r + 1}"
            }
            if (rawLabel.equals("Total", ignoreCase = true) ||
                rawLabel.equals("Totals", ignoreCase = true) ||
                rawLabel.equals("Total Spend", ignoreCase = true) ||
                rawLabel.equals("Average", ignoreCase = true)
            ) {
                continue
            }
            labels.add(rawLabel.ifBlank { "Row ${r + 1}" })
            values.add(num)
            if (xCol >= 0) {
                xValues.add(sheet.cellAt(r, xCol).numericValue ?: (xValues.size + 1).toDouble())
            } else {
                xValues.add((xValues.size + 1).toDouble())
            }
        }

        if (values.isEmpty()) return null

        return ChartSpec(
            title = "${sheet.name}: $headerLabel",
            subtitle = "${chartType.displayName} chart from ${values.size} rows (local engine)",
            chartType = chartType,
            labels = labels.take(18),
            values = values.take(18),
            seriesName = headerLabel,
            xValues = if (chartType == ChartType.SCATTER) xValues.take(18) else emptyList()
        )
    }
}
