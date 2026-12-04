package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.SpreadsheetAiRepository
import com.example.data.local.SampleWorkbooks
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WorkbookRepository
import com.example.data.local.WorkspaceFolder
import com.example.data.templates.SectorTemplate
import com.example.data.templates.SectorTemplates
import com.example.engine.CsvCodec
import com.example.engine.FormulaEngine
import com.example.engine.LocalChartGenerator
import com.example.engine.PdfAndPrintExporter
import com.example.engine.SheetOperations
import com.example.engine.XlsCodec
import com.example.engine.XlsxCodec
import com.example.i18n.AppLanguage
import com.example.model.AiAssistantResponse
import com.example.model.AiChatMessage
import com.example.model.AiMode
import com.example.model.CellAddress
import com.example.model.CellAlignment
import com.example.model.CellData
import com.example.model.CellFormat
import com.example.model.CellRange
import com.example.model.ChartSpec
import com.example.model.ChartType
import com.example.model.ConditionalRule
import com.example.model.DataValidationRule
import com.example.model.NumberFormatType
import com.example.model.SheetData
import com.example.model.Workbook
import com.example.model.WorkbookSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class GridmindUiState(
    val workbook: Workbook = SampleWorkbooks.createBlankWorkbook(),
    val workbooks: List<WorkbookSummary> = emptyList(),
    val folders: List<WorkspaceFolder> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val activeCell: CellAddress = CellAddress(0, 0),
    val rangeAnchor: CellAddress? = null,
    val formulaInput: String = "",
    val clipboardRaw: String? = null,
    val isCutClipboard: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isOnline: Boolean = true,
    val aiMode: AiMode = AiMode.AUTO,
    val aiMessages: List<AiChatMessage> = emptyList(),
    val isAiLoading: Boolean = false,
    val aiStreamChars: Int = 0,
    val lastFailedPrompt: String? = null,
    val selectedChartType: ChartType = ChartType.BAR,
    val lastGeneratedChart: ChartSpec? = null,
    val lastChartInsights: String? = null,
    val isChartLoading: Boolean = false,
    val pivotGroupCol: Int = 0,
    val pivotValueCol: Int = 1,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isWorkspaceLocked: Boolean = false
) {
    val selectedRange: CellRange?
        get() = rangeAnchor?.let { CellRange(it, activeCell) }
}

class GridmindViewModel(
    private val workbookRepo: WorkbookRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val aiRepo: SpreadsheetAiRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _uiState = MutableStateFlow(GridmindUiState())
    val uiState: StateFlow<GridmindUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<Workbook>()
    private val redoStack = ArrayDeque<Workbook>()
    private var aiJob: Job? = null

    private var hasInitializedLock = false

    init {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
        viewModelScope.launch {
            prefsRepo.preferences.collect { prefs ->
                _uiState.update { state ->
                    val lockNeeded = if (!hasInitializedLock) {
                        hasInitializedLock = true
                        prefs.workspaceLockEnabled && prefs.workspacePin.isNotEmpty()
                    } else {
                        state.isWorkspaceLocked && prefs.workspaceLockEnabled
                    }
                    state.copy(preferences = prefs, isWorkspaceLocked = lockNeeded)
                }
            }
        }
        viewModelScope.launch {
            workbookRepo.workbooks.collect { list ->
                _uiState.update { it.copy(workbooks = list) }
            }
        }
        viewModelScope.launch {
            workbookRepo.folders.collect { list ->
                _uiState.update { it.copy(folders = list) }
            }
        }
        viewModelScope.launch {
            val initial = workbookRepo.ensureSeededAndGetLatest()
            setWorkbookState(initial, pushUndo = false)
            refreshLocalChart()
        }
    }

    private fun setWorkbookState(workbook: Workbook, pushUndo: Boolean = true) {
        if (pushUndo) {
            undoStack.addLast(_uiState.value.workbook)
            if (undoStack.size > 30) undoStack.removeFirst()
            redoStack.clear()
        }
        val recalculated = FormulaEngine.recalculateWorkbook(workbook)
        val cell = recalculated.activeSheet.cellAt(_uiState.value.activeCell)
        _uiState.update {
            it.copy(
                workbook = recalculated,
                formulaInput = cell.rawInput,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        viewModelScope.launch {
            workbookRepo.saveWorkbook(recalculated)
        }
    }

    fun selectCell(address: CellAddress, extendRange: Boolean = false) {
        val sheet = _uiState.value.workbook.activeSheet
        val cell = sheet.cellAt(address)
        _uiState.update { state ->
            state.copy(
                activeCell = address,
                rangeAnchor = if (extendRange) (state.rangeAnchor ?: state.activeCell) else null,
                formulaInput = cell.rawInput
            )
        }
    }

    fun updateFormulaInput(input: String) {
        _uiState.update { it.copy(formulaInput = input) }
    }

    fun commitActiveCellEdit(customValue: String? = null) {
        val state = _uiState.value
        val newValue = customValue ?: state.formulaInput
        val sheet = state.workbook.activeSheet
        val addr = state.activeCell
        val validationErr = SheetOperations.validateCellInput(sheet, addr, newValue)
        if (validationErr != null) {
            _uiState.update { it.copy(errorMessage = validationErr) }
            return
        }
        val existing = sheet.cellAt(addr)
        if (existing.rawInput == newValue) return

        val nextCells = sheet.cells.toMutableMap()
        if (newValue.isEmpty() && existing.format == CellFormat() && !existing.isBold) {
            nextCells.remove(addr.key)
        } else {
            nextCells[addr.key] = existing.copy(rawInput = newValue)
        }
        updateActiveSheet(sheet.copy(cells = nextCells))
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        redoStack.addLast(_uiState.value.workbook)
        setWorkbookState(prev, pushUndo = false)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(_uiState.value.workbook)
        setWorkbookState(next, pushUndo = false)
    }

    fun copyActiveCell(cut: Boolean = false) {
        val state = _uiState.value
        val raw = state.workbook.activeSheet.cellAt(state.activeCell).rawInput
        _uiState.update {
            it.copy(
                clipboardRaw = raw,
                isCutClipboard = cut,
                statusMessage = if (cut) "Cut ${state.activeCell.toA1()}" else "Copied ${state.activeCell.toA1()}"
            )
        }
        if (cut) {
            val sheet = state.workbook.activeSheet
            val next = sheet.cells.toMutableMap()
            next.remove(state.activeCell.key)
            updateActiveSheet(sheet.copy(cells = next))
        }
    }

    fun pasteToActiveCell() {
        val state = _uiState.value
        val clip = state.clipboardRaw ?: return
        val sheet = state.workbook.activeSheet
        val existing = sheet.cellAt(state.activeCell)
        val next = sheet.cells.toMutableMap()
        next[state.activeCell.key] = existing.copy(rawInput = clip)
        updateActiveSheet(sheet.copy(cells = next))
    }

    fun autofillSelection() {
        val state = _uiState.value
        val range = state.selectedRange
        if (range == null || range.isSingleCell) {
            _uiState.update { it.copy(statusMessage = "Long-press another cell to select a range for Autofill.") }
            return
        }
        updateActiveSheet(SheetOperations.autofillDown(state.workbook.activeSheet, range))
        _uiState.update { it.copy(statusMessage = "Autofilled ${range.toA1()}") }
    }

    fun mergeOrUnmergeSelection() {
        val state = _uiState.value
        val sheet = state.workbook.activeSheet
        val range = state.selectedRange
        if (range != null && !range.isSingleCell) {
            updateActiveSheet(SheetOperations.mergeRange(sheet, range))
            _uiState.update { it.copy(statusMessage = "Merged ${range.toA1()}") }
        } else {
            val updated = SheetOperations.unmergeAt(sheet, state.activeCell.row, state.activeCell.col)
            if (updated != sheet) {
                updateActiveSheet(updated)
                _uiState.update { it.copy(statusMessage = "Unmerged cell") }
            } else {
                _uiState.update { it.copy(statusMessage = "Long-press a second cell to select a range to merge.") }
            }
        }
    }

    fun toggleFreezeTopRow() {
        val sheet = _uiState.value.workbook.activeSheet
        val nextFrozen = if (sheet.frozenRows > 0) 0 else 1
        updateActiveSheet(sheet.copy(frozenRows = nextFrozen))
        _uiState.update { it.copy(statusMessage = if (nextFrozen > 0) "Top row frozen" else "Rows unfrozen") }
    }

    fun toggleFreezeFirstCol() {
        val sheet = _uiState.value.workbook.activeSheet
        val nextFrozen = if (sheet.frozenCols > 0) 0 else 1
        updateActiveSheet(sheet.copy(frozenCols = nextFrozen))
        _uiState.update { it.copy(statusMessage = if (nextFrozen > 0) "First column frozen" else "Columns unfrozen") }
    }

    fun hideActiveRow() {
        val sheet = _uiState.value.workbook.activeSheet
        val r = _uiState.value.activeCell.row
        updateActiveSheet(sheet.copy(hiddenRows = sheet.hiddenRows + r))
        _uiState.update { it.copy(statusMessage = "Row ${r + 1} hidden") }
    }

    fun hideActiveCol() {
        val sheet = _uiState.value.workbook.activeSheet
        val c = _uiState.value.activeCell.col
        updateActiveSheet(sheet.copy(hiddenCols = sheet.hiddenCols + c))
        _uiState.update { it.copy(statusMessage = "Column ${CellAddress.colToLetters(c)} hidden") }
    }

    fun unhideAllRowsAndCols() {
        val sheet = _uiState.value.workbook.activeSheet
        updateActiveSheet(sheet.copy(hiddenRows = emptySet(), hiddenCols = emptySet()))
        _uiState.update { it.copy(statusMessage = "All hidden rows and columns restored") }
    }

    fun resizeActiveColWidth(widthDp: Float) {
        val sheet = _uiState.value.workbook.activeSheet
        val next = sheet.colWidthsDp.toMutableMap()
        next[_uiState.value.activeCell.col] = widthDp.coerceIn(64f, 260f)
        updateActiveSheet(sheet.copy(colWidthsDp = next))
    }

    fun resizeActiveRowHeight(heightDp: Float) {
        val sheet = _uiState.value.workbook.activeSheet
        val next = sheet.rowHeightsDp.toMutableMap()
        next[_uiState.value.activeCell.row] = heightDp.coerceIn(30f, 120f)
        updateActiveSheet(sheet.copy(rowHeightsDp = next))
    }

    fun toggleCellFormat(transform: (CellFormat) -> CellFormat) {
        val state = _uiState.value
        val sheet = state.workbook.activeSheet
        val targets = state.selectedRange?.allAddresses() ?: listOf(state.activeCell)
        val nextCells = sheet.cells.toMutableMap()
        for (addr in targets) {
            val cell = sheet.cellAt(addr)
            val newFmt = transform(cell.format.copy(bold = cell.effectiveBold))
            nextCells[addr.key] = cell.copy(isBold = newFmt.bold, format = newFmt)
        }
        updateActiveSheet(sheet.copy(cells = nextCells))
    }

    fun setCellAlignment(alignment: CellAlignment) {
        toggleCellFormat { it.copy(alignment = alignment) }
    }

    fun setNumberFormat(formatType: NumberFormatType) {
        toggleCellFormat { it.copy(numberFormat = formatType) }
    }

    fun sortByActiveColumn(ascending: Boolean) {
        val col = _uiState.value.activeCell.col
        updateActiveSheet(SheetOperations.sortRowsByColumn(_uiState.value.workbook.activeSheet, col, ascending))
        _uiState.update { it.copy(statusMessage = "Sorted by ${CellAddress.colToLetters(col)} (${if (ascending) "A→Z" else "Z→A"})") }
    }

    fun filterByActiveColumn(query: String) {
        val col = _uiState.value.activeCell.col
        updateActiveSheet(SheetOperations.filterRowsByColumn(_uiState.value.workbook.activeSheet, col, query))
        _uiState.update { it.copy(statusMessage = if (query.isBlank()) "Filter cleared" else "Filtered by \"$query\"") }
    }

    fun findAndReplace(query: String, replacement: String) {
        val (updated, count) = SheetOperations.findAndReplace(_uiState.value.workbook.activeSheet, query, replacement, true)
        updateActiveSheet(updated)
        _uiState.update { it.copy(statusMessage = "Replaced $count occurrence(s)") }
    }

    fun addConditionalRule(rule: ConditionalRule) {
        val sheet = _uiState.value.workbook.activeSheet
        updateActiveSheet(sheet.copy(conditionalRules = sheet.conditionalRules + rule))
        _uiState.update { it.copy(statusMessage = "Conditional rule added for ${rule.rangeA1}") }
    }

    fun addValidationRule(rule: DataValidationRule) {
        val sheet = _uiState.value.workbook.activeSheet
        val filtered = sheet.validationRules.filterNot { it.rangeA1.equals(rule.rangeA1, ignoreCase = true) }
        updateActiveSheet(sheet.copy(validationRules = filtered + rule))
        _uiState.update { it.copy(statusMessage = "Validation rule applied to ${rule.rangeA1}") }
    }

    fun addNamedRange(name: String, rangeA1: String) {
        val clean = name.trim().replace(Regex("[^A-Za-z0-9_]"), "")
        if (clean.isEmpty()) return
        val wb = _uiState.value.workbook
        val next = wb.namedRanges.toMutableMap()
        next[clean] = rangeA1.trim()
        setWorkbookState(wb.copy(namedRanges = next))
        _uiState.update { it.copy(statusMessage = "Named range '$clean' = $rangeA1") }
    }

    fun addRow() {
        val sheet = _uiState.value.workbook.activeSheet
        val insertAt = _uiState.value.activeCell.row + 1
        val nextCells = HashMap<String, CellData>()
        for ((key, cell) in sheet.cells) {
            val addr = CellAddress.fromKey(key) ?: continue
            val newRow = if (addr.row >= insertAt) addr.row + 1 else addr.row
            nextCells["$newRow,${addr.col}"] = cell
        }
        updateActiveSheet(sheet.copy(rowCount = sheet.rowCount + 1, cells = nextCells))
    }

    fun deleteActiveRow() {
        val sheet = _uiState.value.workbook.activeSheet
        if (sheet.rowCount <= 5) return
        val delRow = _uiState.value.activeCell.row
        val nextCells = HashMap<String, CellData>()
        for ((key, cell) in sheet.cells) {
            val addr = CellAddress.fromKey(key) ?: continue
            when {
                addr.row < delRow -> nextCells[key] = cell
                addr.row > delRow -> nextCells["${addr.row - 1},${addr.col}"] = cell
            }
        }
        updateActiveSheet(sheet.copy(rowCount = sheet.rowCount - 1, cells = nextCells))
    }

    fun addColumn() {
        val sheet = _uiState.value.workbook.activeSheet
        val insertAt = _uiState.value.activeCell.col + 1
        val nextCells = HashMap<String, CellData>()
        for ((key, cell) in sheet.cells) {
            val addr = CellAddress.fromKey(key) ?: continue
            val newCol = if (addr.col >= insertAt) addr.col + 1 else addr.col
            nextCells["${addr.row},$newCol"] = cell
        }
        updateActiveSheet(sheet.copy(colCount = sheet.colCount + 1, cells = nextCells))
    }

    fun deleteActiveColumn() {
        val sheet = _uiState.value.workbook.activeSheet
        if (sheet.colCount <= 3) return
        val delCol = _uiState.value.activeCell.col
        val nextCells = HashMap<String, CellData>()
        for ((key, cell) in sheet.cells) {
            val addr = CellAddress.fromKey(key) ?: continue
            when {
                addr.col < delCol -> nextCells[key] = cell
                addr.col > delCol -> nextCells["${addr.row},${addr.col - 1}"] = cell
            }
        }
        updateActiveSheet(sheet.copy(colCount = sheet.colCount - 1, cells = nextCells))
    }

    private fun updateActiveSheet(updatedSheet: SheetData) {
        val wb = _uiState.value.workbook
        val idx = wb.activeSheetIndex.coerceIn(0, wb.sheets.lastIndex)
        val nextSheets = wb.sheets.toMutableList()
        nextSheets[idx] = updatedSheet
        setWorkbookState(wb.copy(sheets = nextSheets))
    }

    // Sheet tabs
    fun selectSheet(index: Int) {
        val wb = _uiState.value.workbook
        if (index !in wb.sheets.indices) return
        val nextWb = wb.copy(activeSheetIndex = index)
        _uiState.update {
            it.copy(
                workbook = nextWb,
                activeCell = CellAddress(0, 0),
                rangeAnchor = null,
                formulaInput = nextWb.activeSheet.cellAt(0, 0).rawInput
            )
        }
        refreshLocalChart()
    }

    fun addSheet(name: String? = null) {
        val wb = _uiState.value.workbook
        val candidate = name?.trim()?.takeIf { it.isNotEmpty() } ?: "Sheet${wb.sheets.size + 1}"
        val newSheet = SheetData(id = UUID.randomUUID().toString(), name = candidate, rowCount = 35, colCount = 12)
        val nextWb = wb.copy(sheets = wb.sheets + newSheet, activeSheetIndex = wb.sheets.size)
        setWorkbookState(nextWb)
    }

    fun renameSheet(index: Int, newName: String) {
        val clean = newName.trim().take(31)
        if (clean.isEmpty()) return
        val wb = _uiState.value.workbook
        if (index !in wb.sheets.indices) return
        val nextSheets = wb.sheets.toMutableList()
        nextSheets[index] = nextSheets[index].copy(name = clean)
        setWorkbookState(wb.copy(sheets = nextSheets))
    }

    fun deleteSheet(index: Int) {
        val wb = _uiState.value.workbook
        if (wb.sheets.size <= 1 || index !in wb.sheets.indices) return
        val nextSheets = wb.sheets.toMutableList().apply { removeAt(index) }
        val nextActive = wb.activeSheetIndex.coerceIn(0, nextSheets.lastIndex)
        setWorkbookState(wb.copy(sheets = nextSheets, activeSheetIndex = nextActive))
    }

    // Workbook & Folder Workspace
    fun createNewWorkbook(name: String) {
        val wb = SampleWorkbooks.createBlankWorkbook(name.trim().ifBlank { "Untitled Workbook" })
        undoStack.clear()
        redoStack.clear()
        setWorkbookState(wb, pushUndo = false)
        _uiState.update { it.copy(statusMessage = "Created \"${wb.name}\"") }
    }

    fun createFromSectorTemplate(template: SectorTemplate) {
        val wb = SectorTemplates.createWorkbookFromTemplate(template)
        undoStack.clear()
        redoStack.clear()
        setWorkbookState(wb, pushUndo = false)
        _uiState.update {
            it.copy(
                selectedChartType = template.defaultChartType,
                statusMessage = "Created ${template.sector} workbook"
            )
        }
        refreshLocalChart(template.defaultChartType)
    }

    fun openWorkbook(id: String) {
        viewModelScope.launch {
            workbookRepo.loadWorkbook(id)?.let { loaded ->
                undoStack.clear()
                redoStack.clear()
                _uiState.update {
                    it.copy(
                        workbook = loaded,
                        activeCell = CellAddress(0, 0),
                        rangeAnchor = null,
                        formulaInput = loaded.activeSheet.cellAt(0, 0).rawInput,
                        canUndo = false,
                        canRedo = false
                    )
                }
                refreshLocalChart()
            }
        }
    }

    fun renameCurrentWorkbook(newName: String) {
        val clean = newName.trim().take(120)
        if (clean.isEmpty()) return
        setWorkbookState(_uiState.value.workbook.copy(name = clean))
    }

    fun toggleFavoriteWorkbook(id: String) {
        viewModelScope.launch {
            val updated = workbookRepo.toggleFavorite(id)
            if (updated != null && updated.id == _uiState.value.workbook.id) {
                _uiState.update { it.copy(workbook = updated) }
            }
        }
    }

    fun assignWorkbookToFolder(workbookId: String, folderId: String?) {
        viewModelScope.launch {
            workbookRepo.assignFolder(workbookId, folderId)
            if (_uiState.value.workbook.id == workbookId) {
                _uiState.update { it.copy(workbook = it.workbook.copy(folderId = folderId)) }
            }
        }
    }

    fun createFolder(name: String, colorHex: String = "#217346") {
        if (name.isBlank()) return
        viewModelScope.launch {
            workbookRepo.createOrUpdateFolder(name, colorHex)
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            workbookRepo.deleteFolder(folderId)
        }
    }

    fun deleteWorkbook(id: String) {
        viewModelScope.launch {
            workbookRepo.deleteWorkbook(id)
            if (_uiState.value.workbook.id == id) {
                val next = workbookRepo.ensureSeededAndGetLatest()
                setWorkbookState(next, pushUndo = false)
            }
        }
    }

    // Import / Export / Print
    fun importSpreadsheet(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val fileName = resolveFileName(context, uri)
                val lower = fileName.lowercase()
                val baseTitle = fileName
                    .removeSuffix(".xlsx")
                    .removeSuffix(".xls")
                    .removeSuffix(".csv")
                    .ifBlank { "Imported Workbook" }
                val importedSheets = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        when {
                            lower.endsWith(".xlsx") -> XlsxCodec.importXlsx(stream, baseTitle)
                            lower.endsWith(".xls") -> XlsCodec.importXls(stream, baseTitle)
                            else -> listOf(CsvCodec.parseCsv(stream, baseTitle))
                        }
                    } ?: throw IllegalStateException("Unable to open selected file.")
                }
                val imported = Workbook(
                    id = UUID.randomUUID().toString(),
                    name = baseTitle,
                    sheets = importedSheets.ifEmpty { listOf(SheetData(id = UUID.randomUUID().toString(), name = "Sheet1")) },
                    activeSheetIndex = 0,
                    updatedAt = System.currentTimeMillis()
                )
                undoStack.clear()
                redoStack.clear()
                setWorkbookState(imported, pushUndo = false)
                _uiState.update { it.copy(statusMessage = "Imported \"$fileName\"") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "Import failed.") }
            }
        }
    }

    fun exportCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val sheet = _uiState.value.workbook.activeSheet
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        CsvCodec.writeCsv(sheet, out)
                    } ?: throw IllegalStateException("Cannot write CSV file.")
                }
                _uiState.update { it.copy(statusMessage = "Exported CSV (${sheet.name})") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "CSV export failed.") }
            }
        }
    }

    fun exportXlsx(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val wb = _uiState.value.workbook
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        XlsxCodec.exportXlsx(wb, out)
                    } ?: throw IllegalStateException("Cannot write XLSX file.")
                }
                _uiState.update { it.copy(statusMessage = "Exported XLSX (${wb.name}.xlsx)") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "XLSX export failed.") }
            }
        }
    }

    fun exportPdf(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val wb = _uiState.value.workbook
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        PdfAndPrintExporter.exportPdf(wb, out)
                    } ?: throw IllegalStateException("Cannot write PDF file.")
                }
                _uiState.update { it.copy(statusMessage = "Exported PDF (${wb.name}.pdf)") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "PDF export failed.") }
            }
        }
    }

    fun printWorkbook(context: Context) {
        try {
            PdfAndPrintExporter.printWorkbook(context, _uiState.value.workbook)
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Print unavailable: ${e.message}") }
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx) ?: "Imported"
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Imported"
    }

    // Smart AI Router + Streaming + Cancel + Retry
    fun setAiMode(mode: AiMode) {
        _uiState.update { it.copy(aiMode = mode) }
    }

    fun sendAiPrompt(prompt: String, modeOverride: AiMode? = null) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val state = _uiState.value
        val mode = modeOverride ?: state.aiMode
        val resolvedMode = aiRepo.resolveMode(mode, clean, state.workbook)

        if (!state.isOnline) {
            _uiState.update {
                it.copy(
                    lastFailedPrompt = clean,
                    aiMessages = it.aiMessages +
                        AiChatMessage(UUID.randomUUID().toString(), true, clean, resolvedMode) +
                        AiChatMessage(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = "Offline mode active: Grid editing, 43 Excel formulas, templates, and local charts remain available offline. Connect to the internet to use ${resolvedMode.label}.",
                            modeUsed = resolvedMode,
                            isError = true
                        )
                )
            }
            return
        }

        aiJob?.cancel()
        val userMsg = AiChatMessage(UUID.randomUUID().toString(), true, clean, resolvedMode)
        _uiState.update {
            it.copy(
                aiMessages = it.aiMessages + userMsg,
                isAiLoading = true,
                aiStreamChars = 0,
                lastFailedPrompt = null
            )
        }

        aiJob = viewModelScope.launch {
            try {
                val response = aiRepo.askAssistant(
                    userPrompt = clean,
                    workbook = _uiState.value.workbook,
                    activeCell = _uiState.value.activeCell,
                    selectedRange = _uiState.value.selectedRange,
                    requestedMode = mode,
                    onStreamProgress = { chars ->
                        _uiState.update { it.copy(aiStreamChars = chars) }
                    }
                )
                _uiState.update { cur ->
                    cur.copy(
                        isAiLoading = false,
                        aiStreamChars = 0,
                        lastGeneratedChart = response.chartSpec ?: cur.lastGeneratedChart,
                        aiMessages = cur.aiMessages + AiChatMessage(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = response.answer,
                            modeUsed = response.modeUsed,
                            response = response
                        )
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isAiLoading = false, aiStreamChars = 0) }
                throw e
            } catch (e: Exception) {
                _uiState.update { cur ->
                    cur.copy(
                        isAiLoading = false,
                        aiStreamChars = 0,
                        lastFailedPrompt = clean,
                        aiMessages = cur.aiMessages + AiChatMessage(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = "AI error (${resolvedMode.label}): ${e.message ?: "Request failed."}",
                            modeUsed = resolvedMode,
                            isError = true
                        )
                    )
                }
            }
        }
    }

    fun cancelAiRequest() {
        aiJob?.cancel()
        aiJob = null
        _uiState.update { it.copy(isAiLoading = false, aiStreamChars = 0, statusMessage = "AI request cancelled") }
    }

    fun retryLastAiPrompt() {
        val last = _uiState.value.lastFailedPrompt ?: return
        sendAiPrompt(last)
    }

    fun applyAiResponsePatches(response: AiAssistantResponse) {
        val wb = _uiState.value.workbook
        var nextWb = wb

        val newName = response.newSheetName?.trim()?.takeIf { it.isNotEmpty() }
        if (newName != null && wb.sheets.none { it.name.equals(newName, ignoreCase = true) }) {
            val newSheet = SheetData(id = UUID.randomUUID().toString(), name = newName, rowCount = 35, colCount = 12)
            nextWb = nextWb.copy(sheets = nextWb.sheets + newSheet, activeSheetIndex = nextWb.sheets.size)
        }

        if (response.cellPatches.isNotEmpty()) {
            val sheetsMutable = nextWb.sheets.toMutableList()
            for (patch in response.cellPatches) {
                val targetIdx = patch.sheetName?.let { sName ->
                    sheetsMutable.indexOfFirst { it.name.equals(sName, ignoreCase = true) }.takeIf { it >= 0 }
                } ?: nextWb.activeSheetIndex
                val sheet = sheetsMutable[targetIdx]
                val addr = CellAddress.parseA1(patch.cellRef) ?: continue
                val cells = sheet.cells.toMutableMap()
                val existing = sheet.cellAt(addr)
                cells[addr.key] = existing.copy(
                    rawInput = patch.value,
                    isBold = patch.isBold || existing.isBold,
                    format = existing.format.copy(bold = patch.isBold || existing.format.bold)
                )
                sheetsMutable[targetIdx] = sheet.copy(
                    rowCount = maxOf(sheet.rowCount, addr.row + 5),
                    colCount = maxOf(sheet.colCount, addr.col + 3),
                    cells = cells
                )
            }
            nextWb = nextWb.copy(sheets = sheetsMutable)
        } else if (!response.suggestedFormula.isNullOrBlank()) {
            val addr = response.targetCell?.let { CellAddress.parseA1(it) } ?: _uiState.value.activeCell
            val sheet = nextWb.activeSheet
            val cells = sheet.cells.toMutableMap()
            cells[addr.key] = sheet.cellAt(addr).copy(rawInput = response.suggestedFormula)
            val sheetsMutable = nextWb.sheets.toMutableList()
            sheetsMutable[nextWb.activeSheetIndex] = sheet.copy(cells = cells)
            nextWb = nextWb.copy(sheets = sheetsMutable)
        }

        setWorkbookState(nextWb)
        _uiState.update { it.copy(statusMessage = "Applied AI updates to ${nextWb.activeSheet.name}") }
    }

    fun requestAiFormula(instruction: String) {
        val state = _uiState.value
        if (!state.isOnline) {
            _uiState.update { it.copy(errorMessage = "Internet connection required for AI formula generation.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAiLoading = true) }
            try {
                val res = aiRepo.generateFormula(instruction, state.workbook, state.activeCell, state.selectedRange)
                commitActiveCellEdit(res.formula)
                _uiState.update { it.copy(isAiLoading = false, statusMessage = "${res.formula}: ${res.explanation}") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isAiLoading = false, errorMessage = e.message ?: "Formula AI failed.") }
            }
        }
    }

    // Charts & Analytics
    fun selectChartType(chartType: ChartType) {
        _uiState.update { it.copy(selectedChartType = chartType) }
        refreshLocalChart(chartType)
    }

    fun refreshLocalChart(chartType: ChartType = _uiState.value.selectedChartType) {
        val state = _uiState.value
        val spec = LocalChartGenerator.generateFromSheet(state.workbook.activeSheet, state.selectedRange, chartType)
        _uiState.update {
            it.copy(
                lastGeneratedChart = spec,
                lastChartInsights = if (spec == null) "Select numeric columns to plot a chart." else it.lastChartInsights
            )
        }
    }

    fun generateAiChartAnalysis() {
        val state = _uiState.value
        if (!state.isOnline) {
            refreshLocalChart()
            _uiState.update { it.copy(statusMessage = "Offline chart generated locally.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isChartLoading = true) }
            try {
                val res = aiRepo.analyzeAndGenerateChart(state.workbook, state.activeCell, state.selectedRange, state.selectedChartType)
                _uiState.update {
                    it.copy(
                        isChartLoading = false,
                        lastGeneratedChart = res.chartSpec,
                        lastChartInsights = res.insights
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isChartLoading = false, errorMessage = e.message ?: "AI chart error") }
            }
        }
    }

    fun setPivotColumns(groupCol: Int, valueCol: Int) {
        _uiState.update { it.copy(pivotGroupCol = groupCol, pivotValueCol = valueCol) }
    }

    // Preferences & Workspace Security
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setReducedMotion(enabled)
        }
    }

    fun setWorkspaceLock(enabled: Boolean, pin: String? = null) {
        viewModelScope.launch {
            prefsRepo.setWorkspaceLock(enabled, pin)
            _uiState.update {
                it.copy(
                    isWorkspaceLocked = false,
                    statusMessage = if (enabled) "Workspace lock enabled" else "Workspace lock disabled"
                )
            }
        }
    }

    fun unlockWorkspace(pinAttempt: String): Boolean {
        val expected = _uiState.value.preferences.workspacePin
        val ok = expected.isEmpty() || pinAttempt == expected
        if (ok) {
            _uiState.update { it.copy(isWorkspaceLocked = false, errorMessage = null) }
        } else {
            _uiState.update { it.copy(errorMessage = "Incorrect workspace PIN.") }
        }
        return ok
    }

    fun markOnboardingCompleted(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            prefsRepo.setOnboardingCompleted(true)
        }
    }

    fun deleteLocalWorkspaceData() {
        viewModelScope.launch {
            workbookRepo.clearAllForOwner()
            val fresh = workbookRepo.ensureSeededAndGetLatest()
            undoStack.clear()
            redoStack.clear()
            setWorkbookState(fresh, pushUndo = false)
            _uiState.update { it.copy(statusMessage = "Local workspace reset to clean state") }
        }
    }

    fun clearStatusOrError() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    class Factory(
        private val workbookRepo: WorkbookRepository,
        private val prefsRepo: UserPreferencesRepository,
        private val aiRepo: SpreadsheetAiRepository,
        private val networkMonitor: NetworkMonitor
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GridmindViewModel(
                workbookRepo = workbookRepo,
                prefsRepo = prefsRepo,
                aiRepo = aiRepo,
                networkMonitor = networkMonitor
            ) as T
        }
    }
}
