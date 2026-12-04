package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SheetOperations
import com.example.model.CellAddress
import com.example.model.CellAlignment
import com.example.model.CellRange
import com.example.model.SheetData
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelMintTint
import com.example.ui.theme.FormulaBlue
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.GridSelectionBg
import com.example.ui.theme.HeaderBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SheetSurface

private val ROW_HEADER_WIDTH = 44.dp
private val DEFAULT_CELL_WIDTH = 108f
private val DEFAULT_CELL_HEIGHT = 40f

@Composable
fun SpreadsheetGrid(
    sheet: SheetData,
    activeCell: CellAddress,
    selectedRange: CellRange?,
    onSelectCell: (CellAddress, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    val visibleCols = (0 until sheet.colCount).filter { it !in sheet.hiddenCols }
    val visibleRows = (0 until sheet.rowCount).filter { it !in sheet.hiddenRows }
    val frozenRowsList = visibleRows.take(sheet.frozenRows)
    val bodyRowsList = visibleRows.drop(sheet.frozenRows)

    fun colWidth(col: Int): Dp = (sheet.colWidthsDp[col] ?: DEFAULT_CELL_WIDTH).dp
    fun rowHeight(row: Int): Dp = (sheet.rowHeightsDp[row] ?: DEFAULT_CELL_HEIGHT).dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SheetSurface)
    ) {
        // Column headers (pinned vertically)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(hScroll)
                .background(HeaderBg)
        ) {
            Box(
                modifier = Modifier
                    .width(ROW_HEADER_WIDTH)
                    .height(34.dp)
                    .background(ExcelMintTint)
                    .border(0.5.dp, GridLineGray),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (sheet.frozenRows > 0 || sheet.frozenCols > 0) "❄" else "#",
                    color = ExcelDarkGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
            for (c in visibleCols) {
                val isColSelected = activeCell.col == c || (selectedRange?.let { c in it.minCol..it.maxCol } == true)
                Box(
                    modifier = Modifier
                        .width(colWidth(c))
                        .height(34.dp)
                        .background(if (isColSelected) ExcelMintTint else HeaderBg)
                        .border(0.5.dp, GridLineGray),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = CellAddress.colToLetters(c),
                        color = if (isColSelected) ExcelDarkGreen else InkSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Pinned frozen top rows (if frozenRows > 0)
        for (r in frozenRowsList) {
            GridRowItem(
                row = r,
                visibleCols = visibleCols,
                sheet = sheet,
                activeCell = activeCell,
                selectedRange = selectedRange,
                rowHeight = rowHeight(r),
                colWidth = ::colWidth,
                hScroll = hScroll,
                isFrozenRow = true,
                onSelectCell = onSelectCell
            )
        }

        // Scrollable grid rows
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(bodyRowsList, key = { it }) { r ->
                GridRowItem(
                    row = r,
                    visibleCols = visibleCols,
                    sheet = sheet,
                    activeCell = activeCell,
                    selectedRange = selectedRange,
                    rowHeight = rowHeight(r),
                    colWidth = ::colWidth,
                    hScroll = hScroll,
                    isFrozenRow = false,
                    onSelectCell = onSelectCell
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridRowItem(
    row: Int,
    visibleCols: List<Int>,
    sheet: SheetData,
    activeCell: CellAddress,
    selectedRange: CellRange?,
    rowHeight: Dp,
    colWidth: (Int) -> Dp,
    hScroll: androidx.compose.foundation.ScrollState,
    isFrozenRow: Boolean,
    onSelectCell: (CellAddress, Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(hScroll)
    ) {
        val isRowSelected = activeCell.row == row || (selectedRange?.let { row in it.minRow..it.maxRow } == true)
        Box(
            modifier = Modifier
                .width(ROW_HEADER_WIDTH)
                .height(rowHeight)
                .background(if (isRowSelected) ExcelMintTint else HeaderBg)
                .border(0.5.dp, GridLineGray),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${row + 1}",
                color = if (isRowSelected) ExcelDarkGreen else InkSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = if (isRowSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp
            )
        }

        for (c in visibleCols) {
            val mergeRegion = sheet.mergedRegions.firstOrNull { it.contains(row, c) }
            if (mergeRegion != null && !mergeRegion.isTopLeft(row, c)) {
                // Skip non-origin cell inside merged region; top-left spans full merged width
                continue
            }
            val spanWidth = if (mergeRegion != null) {
                (mergeRegion.startCol..mergeRegion.endCol).fold(0.dp) { acc, mc ->
                    if (mc !in sheet.hiddenCols) acc + colWidth(mc) else acc
                }
            } else colWidth(c)

            val addr = CellAddress(row, c)
            val cell = sheet.cellAt(row, c)
            val isActive = activeCell == addr
            val inRange = selectedRange?.contains(row, c) == true
            val condColors = SheetOperations.evaluateConditionalColors(sheet, row, c, cell)

            val customBg = condColors?.first?.let { parseHexOrNull(it) }
                ?: cell.format.bgColorHex?.let { parseHexOrNull(it) }

            val bg = when {
                cell.isError -> ErrorBg
                isActive -> GridSelectionBg
                inRange -> ExcelMintTint.copy(alpha = 0.72f)
                customBg != null -> customBg
                isFrozenRow -> HeaderBg
                else -> SheetSurface
            }

            val customFg = condColors?.second?.let { parseHexOrNull(it) }
                ?: cell.format.textColorHex?.let { parseHexOrNull(it) }

            val textColor = when {
                cell.isError -> ErrorRed
                customFg != null -> customFg
                cell.isFormula -> FormulaBlue
                else -> InkPrimary
            }

            val resolvedAlign = when (cell.format.alignment) {
                CellAlignment.LEFT -> Alignment.CenterStart
                CellAlignment.CENTER -> Alignment.Center
                CellAlignment.RIGHT -> Alignment.CenterEnd
                CellAlignment.AUTO -> if (cell.numericValue != null) Alignment.CenterEnd else Alignment.CenterStart
            }
            val textAlign = when (resolvedAlign) {
                Alignment.CenterEnd -> TextAlign.End
                Alignment.Center -> TextAlign.Center
                else -> TextAlign.Start
            }

            Box(
                modifier = Modifier
                    .width(spanWidth)
                    .height(rowHeight)
                    .background(bg)
                    .border(
                        width = when {
                            isActive -> 2.dp
                            cell.format.hasBorder -> 1.dp
                            else -> 0.5.dp
                        },
                        color = when {
                            isActive -> ExcelGreen
                            cell.format.hasBorder -> InkSecondary.copy(alpha = 0.5f)
                            else -> GridLineGray
                        }
                    )
                    .combinedClickable(
                        onClick = { onSelectCell(addr, false) },
                        onLongClick = { onSelectCell(addr, true) }
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp)
                    .testTag("cell_${addr.toA1()}"),
                contentAlignment = resolvedAlign
            ) {
                Text(
                    text = cell.computedValue,
                    color = textColor,
                    fontFamily = if (cell.numericValue != null || cell.isFormula) JetBrainsMonoFamily else null,
                    fontSize = cell.format.fontSizeSp.sp,
                    fontWeight = if (cell.effectiveBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (cell.format.italic) FontStyle.Italic else FontStyle.Normal,
                    textDecoration = if (cell.format.underline) TextDecoration.Underline else TextDecoration.None,
                    textAlign = textAlign,
                    maxLines = if (cell.format.wrapText) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun parseHexOrNull(hex: String): Color? {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}
