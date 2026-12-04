package com.example.engine

import com.example.model.CellAddress
import com.example.model.CellData
import com.example.model.CellRange
import com.example.model.ConditionalOp
import com.example.model.DataValidationRule
import com.example.model.KpiMetric
import com.example.model.MergedRegion
import com.example.model.PivotRow
import com.example.model.SheetData
import com.example.model.ValidationType

object SheetOperations {

    fun shiftFormulaReferences(formula: String, rowDelta: Int, colDelta: Int): String {
        if (!formula.startsWith("=")) return formula
        val regex = Regex("(\\$?)([A-Za-z]+)(\\$?)([1-9][0-9]*)")
        return regex.replace(formula) { match ->
            val colAbs = match.groupValues[1]
            val colStr = match.groupValues[2]
            val rowAbs = match.groupValues[3]
            val rowNum = match.groupValues[4].toIntOrNull() ?: return@replace match.value
            val colIdx = CellAddress.lettersToCol(colStr) ?: return@replace match.value
            val newCol = if (colAbs == "$") colIdx else (colIdx + colDelta).coerceAtLeast(0)
            val newRow = if (rowAbs == "$") rowNum - 1 else (rowNum - 1 + rowDelta).coerceAtLeast(0)
            "$colAbs${CellAddress.colToLetters(newCol)}$rowAbs${newRow + 1}"
        }
    }

    fun autofillDown(sheet: SheetData, range: CellRange): SheetData {
        val nextCells = sheet.cells.toMutableMap()
        for (c in range.minCol..range.maxCol) {
            val seedCell = sheet.cellAt(range.minRow, c)
            val secondCell = if (range.rowCountCompat() >= 2) sheet.cellAt(range.minRow + 1, c) else null
            val step = if (seedCell.numericValue != null && secondCell?.numericValue != null && !seedCell.isFormula && !secondCell.isFormula) {
                secondCell.numericValue - seedCell.numericValue
            } else null

            for (r in range.minRow..range.maxRow) {
                val delta = r - range.minRow
                if (delta == 0) continue
                val filledRaw = when {
                    seedCell.rawInput.startsWith("=") -> shiftFormulaReferences(seedCell.rawInput, delta, 0)
                    step != null -> FormulaEngine.formatNumber((seedCell.numericValue ?: 0.0) + step * delta)
                    else -> seedCell.rawInput
                }
                nextCells["$r,$c"] = seedCell.copy(rawInput = filledRaw)
            }
        }
        return sheet.copy(cells = nextCells)
    }

    private fun CellRange.rowCountCompat(): Int = maxRow - minRow + 1

    fun findAndReplace(
        sheet: SheetData,
        query: String,
        replacement: String,
        replaceAll: Boolean = true
    ): Pair<SheetData, Int> {
        if (query.isEmpty()) return sheet to 0
        var count = 0
        val nextCells = sheet.cells.toMutableMap()
        val sortedKeys = nextCells.keys.sorted()
        for (key in sortedKeys) {
            val cell = nextCells[key] ?: continue
            if (cell.rawInput.contains(query, ignoreCase = true)) {
                val updatedRaw = cell.rawInput.replace(query, replacement, ignoreCase = true)
                nextCells[key] = cell.copy(rawInput = updatedRaw)
                count++
                if (!replaceAll) break
            }
        }
        return sheet.copy(cells = nextCells) to count
    }

    fun sortRowsByColumn(
        sheet: SheetData,
        sortCol: Int,
        ascending: Boolean,
        hasHeaderRow: Boolean = true
    ): SheetData {
        val startRow = if (hasHeaderRow) 1 else 0
        val populatedMaxRow = sheet.cells.keys
            .mapNotNull { CellAddress.fromKey(it)?.row }
            .maxOrNull() ?: return sheet
        if (populatedMaxRow <= startRow) return sheet

        val rowIndices = (startRow..populatedMaxRow).filter { r ->
            (0 until sheet.colCount).any { c -> sheet.cellAt(r, c).rawInput.isNotBlank() }
        }
        if (rowIndices.size <= 1) return sheet

        val sortedRowIndices = rowIndices.sortedWith { r1, r2 ->
            val c1 = sheet.cellAt(r1, sortCol)
            val c2 = sheet.cellAt(r2, sortCol)
            val e1 = c1.computedValue.isBlank()
            val e2 = c2.computedValue.isBlank()
            when {
                e1 && e2 -> 0
                e1 -> 1
                e2 -> -1
                else -> {
                    val cmp = if (c1.numericValue != null && c2.numericValue != null) {
                        c1.numericValue.compareTo(c2.numericValue)
                    } else {
                        c1.computedValue.compareTo(c2.computedValue, ignoreCase = true)
                    }
                    if (ascending) cmp else -cmp
                }
            }
        }

        val nextCells = sheet.cells.toMutableMap()
        rowIndices.forEachIndexed { idx, targetRow ->
            for (c in 0 until sheet.colCount) {
                nextCells.remove("$targetRow,$c")
            }
            val srcRow = sortedRowIndices[idx]
            for (c in 0 until sheet.colCount) {
                val srcCell = sheet.cells["$srcRow,$c"]
                if (srcCell != null) {
                    nextCells["$targetRow,$c"] = srcCell
                }
            }
        }
        return sheet.copy(cells = nextCells)
    }

    fun filterRowsByColumn(
        sheet: SheetData,
        filterCol: Int,
        query: String,
        hasHeaderRow: Boolean = true
    ): SheetData {
        if (query.isBlank()) {
            return sheet.copy(hiddenRows = emptySet())
        }
        val startRow = if (hasHeaderRow) 1 else 0
        val populatedMaxRow = sheet.cells.keys
            .mapNotNull { CellAddress.fromKey(it)?.row }
            .maxOrNull() ?: return sheet
        val hidden = HashSet<Int>()
        for (r in startRow..populatedMaxRow) {
            val cellText = sheet.cellAt(r, filterCol).computedValue
            val rowHasAny = (0 until sheet.colCount).any { c -> sheet.cellAt(r, c).rawInput.isNotBlank() }
            if (rowHasAny && !cellText.contains(query.trim(), ignoreCase = true)) {
                hidden.add(r)
            }
        }
        return sheet.copy(hiddenRows = hidden)
    }

    fun mergeRange(sheet: SheetData, range: CellRange): SheetData {
        if (range.isSingleCell) return sheet
        val region = MergedRegion(range.minRow, range.minCol, range.maxRow, range.maxCol)
        val filtered = sheet.mergedRegions.filterNot { existing ->
            existing.startRow <= region.endRow && existing.endRow >= region.startRow &&
                existing.startCol <= region.endCol && existing.endCol >= region.startCol
        }
        return sheet.copy(mergedRegions = filtered + region)
    }

    fun unmergeAt(sheet: SheetData, row: Int, col: Int): SheetData {
        return sheet.copy(mergedRegions = sheet.mergedRegions.filterNot { it.contains(row, col) })
    }

    fun validateCellInput(sheet: SheetData, addr: CellAddress, rawInput: String): String? {
        if (rawInput.isEmpty() || rawInput.startsWith("=")) return null
        val rule: DataValidationRule = sheet.validationRules.firstOrNull { r ->
            CellRange.parseA1Range(r.rangeA1)?.contains(addr.row, addr.col) == true
        } ?: return null

        return when (rule.type) {
            ValidationType.NONE -> null
            ValidationType.NON_EMPTY -> if (rawInput.isBlank()) "Cell ${addr.toA1()} cannot be empty." else null
            ValidationType.NUMBER_RANGE -> {
                val n = rawInput.replace(",", "").toDoubleOrNull()
                    ?: return "Cell ${addr.toA1()} requires a number."
                val min = rule.minVal
                val max = rule.maxVal
                if ((min != null && n < min) || (max != null && n > max)) {
                    "Value for ${addr.toA1()} must be between ${min ?: "-∞"} and ${max ?: "∞"}."
                } else null
            }
            ValidationType.LIST -> {
                if (rule.options.isNotEmpty() && rule.options.none { it.equals(rawInput.trim(), ignoreCase = true) }) {
                    "Cell ${addr.toA1()} must be one of: ${rule.options.joinToString(", ")}"
                } else null
            }
        }
    }

    fun evaluateConditionalColors(sheet: SheetData, row: Int, col: Int, cell: CellData): Pair<String, String>? {
        for (rule in sheet.conditionalRules) {
            val range = CellRange.parseA1Range(rule.rangeA1) ?: continue
            if (!range.contains(row, col)) continue
            if (cell.computedValue.isBlank()) continue
            val matched = when (rule.op) {
                ConditionalOp.GREATER_THAN -> {
                    val t = rule.targetValue.toDoubleOrNull()
                    val v = cell.numericValue
                    t != null && v != null && v > t
                }
                ConditionalOp.LESS_THAN -> {
                    val t = rule.targetValue.toDoubleOrNull()
                    val v = cell.numericValue
                    t != null && v != null && v < t
                }
                ConditionalOp.EQUALS -> cell.computedValue.equals(rule.targetValue, ignoreCase = true)
                ConditionalOp.CONTAINS -> cell.computedValue.contains(rule.targetValue, ignoreCase = true)
            }
            if (matched) return rule.bgColorHex to rule.textColorHex
        }
        return null
    }

    fun computePivotTable(sheet: SheetData, groupCol: Int, valueCol: Int): List<PivotRow> {
        val groups = LinkedHashMap<String, MutableList<Double>>()
        val maxRow = sheet.cells.keys.mapNotNull { CellAddress.fromKey(it)?.row }.maxOrNull() ?: 0
        for (r in 1..maxRow) {
            val key = sheet.cellAt(r, groupCol).computedValue.trim()
            val num = sheet.cellAt(r, valueCol).numericValue
            if (key.isNotEmpty() && num != null &&
                !key.equals("Total", ignoreCase = true) &&
                !key.equals("Average", ignoreCase = true)
            ) {
                groups.getOrPut(key) { ArrayList() }.add(num)
            }
        }
        return groups.entries.map { (key, vals) ->
            PivotRow(
                groupKey = key,
                count = vals.size,
                sum = vals.sum(),
                average = vals.average()
            )
        }.sortedByDescending { it.sum }
    }

    fun extractKpis(sheet: SheetData): List<KpiMetric> {
        val numericCells = sheet.cells.values.mapNotNull { it.numericValue }
        if (numericCells.isEmpty()) return emptyList()
        val populatedCount = sheet.cells.values.count { it.rawInput.isNotBlank() }
        val formulaCount = sheet.cells.values.count { it.isFormula }
        return listOf(
            KpiMetric("Total Cells", populatedCount.toString()),
            KpiMetric("Formulas", formulaCount.toString()),
            KpiMetric("Sum", FormulaEngine.formatNumber(numericCells.sum())),
            KpiMetric("Max", FormulaEngine.formatNumber(numericCells.max()))
        )
    }
}
