package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CellAddress
import com.example.model.ConditionalOp
import com.example.model.ConditionalRule
import com.example.model.DataValidationRule
import com.example.model.ValidationType
import com.example.ui.components.ExcelRibbonToolbar
import com.example.ui.components.FormulaBar
import com.example.ui.components.SheetTabsBar
import com.example.ui.components.SpreadsheetGrid
import com.example.ui.theme.AppBackground
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.GridmindUiState
import com.example.ui.viewmodel.GridmindViewModel
import java.util.UUID

private val BG_HIGHLIGHT_CYCLE = listOf(null, "#DCFCE7", "#FEF3C7", "#DBEAFE", "#FCE7F3")

@Composable
fun SpreadsheetEditorScreen(
    state: GridmindUiState,
    viewModel: GridmindViewModel,
    onImportFile: () -> Unit,
    onExportCsv: () -> Unit,
    onExportXlsx: () -> Unit,
    onExportPdf: () -> Unit,
    onPrint: () -> Unit
) {
    val activeSheet = state.workbook.activeSheet
    val activeCellData = activeSheet.cellAt(state.activeCell)

    var showAiFormulaDialog by remember { mutableStateOf(false) }
    var showFindReplaceDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showCondDialog by remember { mutableStateOf(false) }
    var showValDialog by remember { mutableStateOf(false) }
    var showNamedRangeDialog by remember { mutableStateOf(false) }
    var showResizeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        ExcelRibbonToolbar(
            canUndo = state.canUndo,
            canRedo = state.canRedo,
            hasClipboard = state.clipboardRaw != null,
            isBold = activeCellData.effectiveBold,
            isItalic = activeCellData.format.italic,
            isUnderline = activeCellData.format.underline,
            isWrapped = activeCellData.format.wrapText,
            onUndo = viewModel::undo,
            onRedo = viewModel::redo,
            onCopy = { viewModel.copyActiveCell(cut = false) },
            onCut = { viewModel.copyActiveCell(cut = true) },
            onPaste = viewModel::pasteToActiveCell,
            onAutofill = viewModel::autofillSelection,
            onMerge = viewModel::mergeOrUnmergeSelection,
            onToggleFreezeRow = viewModel::toggleFreezeTopRow,
            onToggleFreezeCol = viewModel::toggleFreezeFirstCol,
            onToggleBold = { viewModel.toggleCellFormat { it.copy(bold = !it.bold) } },
            onToggleItalic = { viewModel.toggleCellFormat { it.copy(italic = !it.italic) } },
            onToggleUnderline = { viewModel.toggleCellFormat { it.copy(underline = !it.underline) } },
            onToggleBorder = { viewModel.toggleCellFormat { it.copy(hasBorder = !it.hasBorder) } },
            onToggleWrap = { viewModel.toggleCellFormat { it.copy(wrapText = !it.wrapText) } },
            onCycleBgColor = {
                val curIdx = BG_HIGHLIGHT_CYCLE.indexOf(activeCellData.format.bgColorHex)
                val nextHex = BG_HIGHLIGHT_CYCLE[(curIdx + 1) % BG_HIGHLIGHT_CYCLE.size]
                viewModel.toggleCellFormat { it.copy(bgColorHex = nextHex) }
            },
            onSetAlignment = viewModel::setCellAlignment,
            onSetNumberFormat = viewModel::setNumberFormat,
            onAddRow = viewModel::addRow,
            onDeleteRow = viewModel::deleteActiveRow,
            onAddCol = viewModel::addColumn,
            onDeleteCol = viewModel::deleteActiveColumn,
            onHideRow = viewModel::hideActiveRow,
            onUnhideAll = viewModel::unhideAllRowsAndCols,
            onOpenResizeDialog = { showResizeDialog = true },
            onSortAsc = { viewModel.sortByActiveColumn(ascending = true) },
            onSortDesc = { viewModel.sortByActiveColumn(ascending = false) },
            onOpenFilterDialog = { showFilterDialog = true },
            onOpenFindReplaceDialog = { showFindReplaceDialog = true },
            onOpenConditionalDialog = { showCondDialog = true },
            onOpenValidationDialog = { showValDialog = true },
            onOpenNamedRangeDialog = { showNamedRangeDialog = true },
            onImportFile = onImportFile,
            onExportCsv = onExportCsv,
            onExportXlsx = onExportXlsx,
            onExportPdf = onExportPdf,
            onPrint = onPrint
        )

        FormulaBar(
            activeCell = state.activeCell,
            selectedRange = state.selectedRange,
            formulaInput = state.formulaInput,
            onFormulaChange = viewModel::updateFormulaInput,
            onCommit = { viewModel.commitActiveCellEdit() },
            onOpenAiFormula = { showAiFormulaDialog = true }
        )

        SpreadsheetGrid(
            sheet = activeSheet,
            activeCell = state.activeCell,
            selectedRange = state.selectedRange,
            onSelectCell = { addr, extend ->
                viewModel.commitActiveCellEdit()
                viewModel.selectCell(addr, extendRange = extend)
            },
            modifier = Modifier.weight(1f)
        )

        SheetTabsBar(
            sheets = state.workbook.sheets,
            activeIndex = state.workbook.activeSheetIndex,
            onSelectSheet = viewModel::selectSheet,
            onAddSheet = { viewModel.addSheet() },
            onRenameSheet = viewModel::renameSheet,
            onDeleteSheet = viewModel::deleteSheet
        )
    }

    if (showAiFormulaDialog) {
        var prompt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAiFormulaDialog = false },
            title = { Text("AI Formula Generator (${state.activeCell.toA1()})") },
            text = {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Describe calculation (e.g. Sum B2 to B10 if Status is Paid)") },
                    minLines = 2
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.requestAiFormula(prompt)
                        showAiFormulaDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showAiFormulaDialog = false }) { Text("Cancel") } }
        )
    }

    if (showFindReplaceDialog) {
        var find by remember { mutableStateOf("") }
        var replace by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFindReplaceDialog = false },
            title = { Text("Find & Replace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = find, onValueChange = { find = it }, label = { Text("Find text") }, singleLine = true)
                    OutlinedTextField(value = replace, onValueChange = { replace = it }, label = { Text("Replace with") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.findAndReplace(find, replace)
                        showFindReplaceDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Replace All") }
            },
            dismissButton = { TextButton(onClick = { showFindReplaceDialog = false }) { Text("Cancel") } }
        )
    }

    if (showFilterDialog) {
        var query by remember { mutableStateOf("") }
        val colName = CellAddress.colToLetters(state.activeCell.col)
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter Column $colName") },
            text = {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Keep rows containing (blank clears filter)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.filterByActiveColumn(query)
                        showFilterDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Apply Filter") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.filterByActiveColumn("")
                    showFilterDialog = false
                }) { Text("Clear Filter") }
            }
        )
    }

    if (showCondDialog) {
        val defaultRange = state.selectedRange?.toA1() ?: state.activeCell.toA1()
        var rangeText by remember { mutableStateOf(defaultRange) }
        var op by remember { mutableStateOf(ConditionalOp.GREATER_THAN) }
        var target by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showCondDialog = false },
            title = { Text("Conditional Formatting") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rangeText, onValueChange = { rangeText = it }, label = { Text("Range (e.g. D2:D10)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ConditionalOp.entries.forEach { candidate ->
                            FilterChip(
                                selected = op == candidate,
                                onClick = { op = candidate },
                                label = { Text(candidate.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Compare value") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addConditionalRule(
                            ConditionalRule(UUID.randomUUID().toString(), rangeText, op, target)
                        )
                        showCondDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Add Rule") }
            },
            dismissButton = { TextButton(onClick = { showCondDialog = false }) { Text("Cancel") } }
        )
    }

    if (showValDialog) {
        val defaultRange = state.selectedRange?.toA1() ?: state.activeCell.toA1()
        var rangeText by remember { mutableStateOf(defaultRange) }
        var minVal by remember { mutableStateOf("0") }
        var maxVal by remember { mutableStateOf("10000") }
        AlertDialog(
            onDismissRequest = { showValDialog = false },
            title = { Text("Number Data Validation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rangeText, onValueChange = { rangeText = it }, label = { Text("Range") })
                    OutlinedTextField(value = minVal, onValueChange = { minVal = it }, label = { Text("Minimum number") })
                    OutlinedTextField(value = maxVal, onValueChange = { maxVal = it }, label = { Text("Maximum number") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addValidationRule(
                            DataValidationRule(
                                rangeA1 = rangeText,
                                type = ValidationType.NUMBER_RANGE,
                                minVal = minVal.toDoubleOrNull(),
                                maxVal = maxVal.toDoubleOrNull()
                            )
                        )
                        showValDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showValDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNamedRangeDialog) {
        val defaultRange = state.selectedRange?.toA1() ?: state.activeCell.toA1()
        var name by remember { mutableStateOf("") }
        var rangeText by remember { mutableStateOf(defaultRange) }
        AlertDialog(
            onDismissRequest = { showNamedRangeDialog = false },
            title = { Text("Define Named Range") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (e.g. RevenueCol)") })
                    OutlinedTextField(value = rangeText, onValueChange = { rangeText = it }, label = { Text("Range (e.g. D2:D10)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addNamedRange(name, rangeText)
                        showNamedRangeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNamedRangeDialog = false }) { Text("Cancel") } }
        )
    }

    if (showResizeDialog) {
        var colW by remember { mutableFloatStateOf(activeSheet.colWidthsDp[state.activeCell.col] ?: 108f) }
        var rowH by remember { mutableFloatStateOf(activeSheet.rowHeightsDp[state.activeCell.row] ?: 40f) }
        AlertDialog(
            onDismissRequest = { showResizeDialog = false },
            title = { Text("Resize Column & Row") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Column ${CellAddress.colToLetters(state.activeCell.col)} Width: ${colW.toInt()} dp", fontWeight = FontWeight.SemiBold)
                    Slider(value = colW, onValueChange = { colW = it }, valueRange = 64f..240f)
                    Text("Row ${state.activeCell.row + 1} Height: ${rowH.toInt()} dp", fontWeight = FontWeight.SemiBold)
                    Slider(value = rowH, onValueChange = { rowH = it }, valueRange = 30f..110f)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resizeActiveColWidth(colW)
                        viewModel.resizeActiveRowHeight(rowH)
                        showResizeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen, contentColor = PureWhite)
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showResizeDialog = false }) { Text("Cancel") } }
        )
    }
}
