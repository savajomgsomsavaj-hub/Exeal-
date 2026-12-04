package com.example.model

import kotlin.math.max
import kotlin.math.min

data class CellAddress(
    val row: Int,
    val col: Int
) {
    val key: String get() = "$row,$col"

    fun toA1(): String = "${colToLetters(col)}${row + 1}"

    companion object {
        fun colToLetters(col: Int): String {
            var index = col
            val sb = StringBuilder()
            while (index >= 0) {
                sb.append(('A' + (index % 26)))
                index = (index / 26) - 1
            }
            return sb.reverse().toString()
        }

        fun lettersToCol(letters: String): Int? {
            if (letters.isEmpty()) return null
            var result = 0
            for (ch in letters.uppercase()) {
                if (ch !in 'A'..'Z') return null
                result = result * 26 + (ch - 'A' + 1)
            }
            return result - 1
        }

        fun parseA1(ref: String): CellAddress? {
            val cleaned = ref.trim().replace("$", "")
            val match = Regex("^([A-Za-z]+)([1-9][0-9]*)$").matchEntire(cleaned) ?: return null
            val col = lettersToCol(match.groupValues[1]) ?: return null
            val row = match.groupValues[2].toIntOrNull()?.minus(1) ?: return null
            if (row < 0 || col < 0) return null
            return CellAddress(row = row, col = col)
        }

        fun fromKey(key: String): CellAddress? {
            val parts = key.split(",")
            if (parts.size != 2) return null
            val r = parts[0].toIntOrNull() ?: return null
            val c = parts[1].toIntOrNull() ?: return null
            return CellAddress(r, c)
        }
    }
}

data class CellRange(
    val start: CellAddress,
    val end: CellAddress
) {
    val minRow: Int get() = min(start.row, end.row)
    val maxRow: Int get() = max(start.row, end.row)
    val minCol: Int get() = min(start.col, end.col)
    val maxCol: Int get() = max(start.col, end.col)

    val isSingleCell: Boolean get() = start.row == end.row && start.col == end.col

    fun contains(row: Int, col: Int): Boolean =
        row in minRow..maxRow && col in minCol..maxCol

    fun toA1(): String {
        val topLeft = CellAddress(minRow, minCol).toA1()
        return if (isSingleCell) topLeft else "$topLeft:${CellAddress(maxRow, maxCol).toA1()}"
    }

    fun allAddresses(): List<CellAddress> = buildList {
        for (r in minRow..maxRow) {
            for (c in minCol..maxCol) {
                add(CellAddress(r, c))
            }
        }
    }

    companion object {
        fun parseA1Range(text: String): CellRange? {
            val parts = text.trim().split(":")
            return when (parts.size) {
                1 -> CellAddress.parseA1(parts[0])?.let { CellRange(it, it) }
                2 -> {
                    val s = CellAddress.parseA1(parts[0]) ?: return null
                    val e = CellAddress.parseA1(parts[1]) ?: return null
                    CellRange(s, e)
                }
                else -> null
            }
        }
    }
}

enum class CellAlignment { AUTO, LEFT, CENTER, RIGHT }

enum class NumberFormatType(val label: String) {
    GENERAL("General"),
    NUMBER("Number"),
    CURRENCY("Currency ($)"),
    PERCENT("Percent (%)"),
    DATE("Date (YYYY-MM-DD)")
}

data class CellFormat(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val fontSizeSp: Int = 13,
    val textColorHex: String? = null,
    val bgColorHex: String? = null,
    val hasBorder: Boolean = false,
    val alignment: CellAlignment = CellAlignment.AUTO,
    val numberFormat: NumberFormatType = NumberFormatType.GENERAL,
    val wrapText: Boolean = false
)

data class MergedRegion(
    val startRow: Int,
    val startCol: Int,
    val endRow: Int,
    val endCol: Int
) {
    fun contains(row: Int, col: Int): Boolean =
        row in startRow..endRow && col in startCol..endCol

    fun isTopLeft(row: Int, col: Int): Boolean = row == startRow && col == startCol
}

enum class ConditionalOp(val label: String) {
    GREATER_THAN(">"),
    LESS_THAN("<"),
    EQUALS("="),
    CONTAINS("Contains")
}

data class ConditionalRule(
    val id: String,
    val rangeA1: String,
    val op: ConditionalOp,
    val targetValue: String,
    val bgColorHex: String = "#DCFCE7",
    val textColorHex: String = "#14532D"
)

enum class ValidationType { NONE, NUMBER_RANGE, LIST, NON_EMPTY }

data class DataValidationRule(
    val rangeA1: String,
    val type: ValidationType,
    val minVal: Double? = null,
    val maxVal: Double? = null,
    val options: List<String> = emptyList()
)

data class CellData(
    val rawInput: String = "",
    val computedValue: String = "",
    val isFormula: Boolean = false,
    val isError: Boolean = false,
    val isBold: Boolean = false,
    val numericValue: Double? = null,
    val format: CellFormat = CellFormat()
) {
    val effectiveBold: Boolean get() = isBold || format.bold
}

data class SheetData(
    val id: String,
    val name: String,
    val rowCount: Int = 40,
    val colCount: Int = 14,
    val cells: Map<String, CellData> = emptyMap(),
    val colWidthsDp: Map<Int, Float> = emptyMap(),
    val rowHeightsDp: Map<Int, Float> = emptyMap(),
    val mergedRegions: List<MergedRegion> = emptyList(),
    val frozenRows: Int = 0,
    val frozenCols: Int = 0,
    val hiddenRows: Set<Int> = emptySet(),
    val hiddenCols: Set<Int> = emptySet(),
    val conditionalRules: List<ConditionalRule> = emptyList(),
    val validationRules: List<DataValidationRule> = emptyList()
) {
    fun cellAt(row: Int, col: Int): CellData = cells["$row,$col"] ?: CellData()
    fun cellAt(address: CellAddress): CellData = cellAt(address.row, address.col)
}

data class Workbook(
    val id: String,
    val name: String,
    val sheets: List<SheetData>,
    val activeSheetIndex: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val sector: String = "General",
    val folderId: String? = null,
    val isFavorite: Boolean = false,
    val namedRanges: Map<String, String> = emptyMap(),
    val isCloudSynced: Boolean = false
) {
    val activeSheet: SheetData
        get() = sheets.getOrElse(activeSheetIndex.coerceIn(0, (sheets.size - 1).coerceAtLeast(0))) {
            SheetData(id = "sheet_1", name = "Sheet1")
        }
}

data class WorkbookSummary(
    val id: String,
    val name: String,
    val sheetCount: Int,
    val sheetNames: List<String>,
    val updatedAt: Long,
    val sector: String = "General",
    val folderId: String? = null,
    val isFavorite: Boolean = false,
    val isCloudSynced: Boolean = false
)

enum class ChartType(val displayName: String) {
    BAR("Bar"),
    LINE("Line"),
    PIE("Pie"),
    DOUGHNUT("Doughnut"),
    AREA("Area"),
    SCATTER("Scatter")
}

data class ChartSpec(
    val title: String,
    val subtitle: String = "",
    val chartType: ChartType = ChartType.BAR,
    val labels: List<String>,
    val values: List<Double>,
    val seriesName: String = "Value",
    val xValues: List<Double> = emptyList()
)

data class KpiMetric(
    val label: String,
    val value: String,
    val delta: String? = null
)

data class PivotRow(
    val groupKey: String,
    val count: Int,
    val sum: Double,
    val average: Double
)

data class AiCellPatch(
    val sheetName: String? = null,
    val cellRef: String,
    val value: String,
    val isBold: Boolean = false
)

enum class AiMode(val label: String) {
    AUTO("Smart Auto"),
    FAST("Fast AI"),
    ADVANCED("Advanced Deep AI")
}

data class AiAssistantResponse(
    val answer: String,
    val modeUsed: AiMode = AiMode.FAST,
    val suggestedFormula: String? = null,
    val targetCell: String? = null,
    val newSheetName: String? = null,
    val cellPatches: List<AiCellPatch> = emptyList(),
    val chartSpec: ChartSpec? = null,
    val keyFindings: List<String> = emptyList(),
    val methodology: String? = null,
    val assumptions: List<String> = emptyList(),
    val trends: List<String> = emptyList(),
    val recommendations: List<String> = emptyList()
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val modeUsed: AiMode = AiMode.FAST,
    val response: AiAssistantResponse? = null,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
