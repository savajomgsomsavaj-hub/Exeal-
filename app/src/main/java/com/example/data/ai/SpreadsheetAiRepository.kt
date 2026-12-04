package com.example.data.ai

import android.util.Log
import com.example.model.AiAssistantResponse
import com.example.model.AiCellPatch
import com.example.model.AiMode
import com.example.model.CellAddress
import com.example.model.CellRange
import com.example.model.ChartSpec
import com.example.model.ChartType
import com.example.model.Workbook
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SpreadsheetAiRepo"
private const val ADVANCED_MODEL = "gemini-4-hydrogen"
private const val FAST_MODEL = "gemini-3.5-flash-lite"
private const val ADVANCED_TIMEOUT_MS = 28_000L
private const val FAST_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private val ADVANCED_KEYWORDS = listOf(
    "deep", "analyze", "analysis", "forecast", "anomaly", "anomalies", "trend",
    "trends", "audit", "report", "compare", "multi-sheet", "insight", "recommend",
    "financial", "npv", "irr", "clean", "business intelligence", "executive", "strategy",
    "variance", "risk", "breakdown", "dashboard", "pivot"
)

data class FormulaSuggestionResult(
    val formula: String,
    val explanation: String
)

data class ChartAnalysisResult(
    val insights: String,
    val chartSpec: ChartSpec
)

class SpreadsheetAiRepository {

    fun resolveMode(requestedMode: AiMode, prompt: String, workbook: Workbook): AiMode {
        if (requestedMode != AiMode.AUTO) return requestedMode
        val lower = prompt.lowercase()
        val activePopulated = workbook.activeSheet.cells.values.count { it.rawInput.isNotBlank() }
        val wantsDeep = ADVANCED_KEYWORDS.any { it in lower } ||
            workbook.sheets.size > 1 && ("sheet" in lower || "across" in lower) ||
            activePopulated > 80 ||
            prompt.length > 140
        return if (wantsDeep) AiMode.ADVANCED else AiMode.FAST
    }

    private val systemPrompt: Content by lazy {
        content {
            text(
                """
                You are GRIDMIND AI, an enterprise-grade Excel & personal spreadsheet analyst.
                SUPPORTED EXCEL FUNCTIONS (all 44):
                SUM, AVERAGE, MIN, MAX, COUNT, COUNTA, COUNTIF, COUNTIFS, SUMIF, SUMIFS,
                IF, IFS, AND, OR, NOT, IFERROR, VLOOKUP, HLOOKUP, XLOOKUP, INDEX, MATCH,
                CONCAT, LEFT, RIGHT, MID, LEN, TRIM, UPPER, LOWER,
                TODAY, NOW, DATE, DAY, MONTH, YEAR, ROUND, ABS, PRODUCT, PMT, FV, PV, NPV, IRR.
                
                STRICT RULES:
                1. NEVER fabricate numbers, rows, or facts not present in the workbook snapshot (except when the user explicitly asks you to create a brand-new template or sample table). State any missing values clearly in 'assumptions'.
                2. Always prefix spreadsheet formulas with '=' (e.g. =SUM(D2:D6), =XLOOKUP(A2,B2:B10,C2:C10,"N/A")).
                3. For Advanced Deep Analysis, fill keyFindings, methodology, assumptions, trends, recommendations, and chartSpec accurately.
                4. When generating or modifying cells, output clean A1 cellPatches with isBold=true for headers/totals. Set newSheetName if creating a new sheet.
                """.trimIndent()
            )
        }
    }

    private val assistantSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "answer" to Schema.string(description = "Executive summary or direct answer"),
                "suggestedFormula" to Schema.string(description = "Optional formula starting with '='"),
                "targetCell" to Schema.string(description = "Optional A1 reference for suggestedFormula"),
                "newSheetName" to Schema.string(description = "Optional new worksheet name for new tables/reports"),
                "keyFindings" to Schema.array(items = Schema.string(), description = "Bullet findings grounded in actual cell values"),
                "methodology" to Schema.string(description = "Explanation of calculations, formulas, or statistical approach"),
                "assumptions" to Schema.array(items = Schema.string(), description = "Data caveats, missing fields, or assumptions"),
                "trends" to Schema.array(items = Schema.string(), description = "Observed trends, anomalies, or outliers"),
                "recommendations" to Schema.array(items = Schema.string(), description = "Actionable next steps"),
                "cellPatches" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "sheetName" to Schema.string(description = "Optional target sheet name"),
                            "cellRef" to Schema.string(description = "A1 cell reference like A1 or D8"),
                            "value" to Schema.string(description = "Cell value or formula starting with '='"),
                            "isBold" to Schema.boolean(description = "True for headers/totals")
                        ),
                        optionalProperties = listOf("sheetName", "isBold")
                    )
                ),
                "chartSpec" to chartSchema()
            ),
            optionalProperties = listOf(
                "suggestedFormula",
                "targetCell",
                "newSheetName",
                "keyFindings",
                "methodology",
                "assumptions",
                "trends",
                "recommendations",
                "cellPatches",
                "chartSpec"
            )
        )
    }

    private val formulaOnlySchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "formula" to Schema.string(description = "Valid Excel formula starting with '='"),
                "explanation" to Schema.string(description = "Clear explanation of arguments and logic")
            )
        )
    }

    private val chartAnalysisSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "insights" to Schema.string(description = "Data-backed summary of peaks, distribution, and trends"),
                "chartSpec" to chartSchema()
            )
        )
    }

    private fun chartSchema(): Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Chart title"),
            "subtitle" to Schema.string(description = "Analytical subtitle"),
            "chartType" to Schema.enumeration(
                values = listOf("BAR", "LINE", "PIE", "DOUGHNUT", "AREA", "SCATTER"),
                description = "Recommended visualization type"
            ),
            "labels" to Schema.array(items = Schema.string(), description = "Labels"),
            "values" to Schema.array(items = Schema.double(), description = "Numeric values"),
            "seriesName" to Schema.string(description = "Series display name")
        ),
        optionalProperties = listOf("subtitle", "seriesName")
    )

    private fun createAssistantModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assistantSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val fastAssistantModel by lazy {
        createAssistantModel(FAST_MODEL, ThinkingLevel.MINIMAL)
    }

    private val advancedAssistantModel by lazy {
        createAssistantModel(ADVANCED_MODEL, ThinkingLevel.LOW)
    }

    private fun createFormulaModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = formulaOnlySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val fastFormulaModel by lazy { createFormulaModel(FAST_MODEL, ThinkingLevel.MINIMAL) }
    private val advancedFormulaModel by lazy { createFormulaModel(ADVANCED_MODEL, ThinkingLevel.LOW) }

    private fun createChartModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = chartAnalysisSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val fastChartModel by lazy { createChartModel(FAST_MODEL, ThinkingLevel.MINIMAL) }
    private val advancedChartModel by lazy { createChartModel(ADVANCED_MODEL, ThinkingLevel.LOW) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithModeAndFallback(
        mode: AiMode,
        fastModel: GenerativeModel,
        advancedModel: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (mode == AiMode.FAST) {
            return withTimeout(FAST_TIMEOUT_MS) { block(fastModel) }
        }
        try {
            return withTimeout(ADVANCED_TIMEOUT_MS) { block(advancedModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Advanced model timed out; falling back to fast model", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Advanced model hit transient error; falling back to fast model", e)
        }
        return withTimeout(FAST_TIMEOUT_MS) { block(fastModel) }
    }

    suspend fun askAssistant(
        userPrompt: String,
        workbook: Workbook,
        activeCell: CellAddress,
        selectedRange: CellRange?,
        requestedMode: AiMode = AiMode.AUTO,
        onStreamProgress: (Int) -> Unit = {}
    ): AiAssistantResponse {
        val resolvedMode = resolveMode(requestedMode, userPrompt, workbook)
        val includeAllSheets = resolvedMode == AiMode.ADVANCED
        val contextSnapshot = buildWorkbookContext(workbook, activeCell, selectedRange, includeAllSheets)

        val modeDirective = if (resolvedMode == AiMode.ADVANCED) {
            "MODE: ADVANCED DEEP ANALYSIS. Provide executive summary, keyFindings, methodology, assumptions, trends, recommendations, and chartSpec/cellPatches where helpful."
        } else {
            "MODE: FAST AI. Provide concise, accurate spreadsheet answer, suggestedFormula, or cellPatches rapidly."
        }

        val fullPrompt = """
            $modeDirective
            
            $contextSnapshot

            USER REQUEST:
            $userPrompt
        """.trimIndent()

        val jsonText = runWithModeAndFallback(resolvedMode, fastAssistantModel, advancedAssistantModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                currentCoroutineContext().ensureActive()
                val textPart = chunk.text.orEmpty()
                if (textPart.isNotEmpty()) {
                    buffer.append(textPart)
                    onStreamProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }

        val json = JSONObject(jsonText)
        val answer = json.optString("answer").ifBlank { "Analysis complete." }
        val suggestedFormula = json.optString("suggestedFormula").takeIf { it.isNotBlank() && it != "null" }
        val targetCell = json.optString("targetCell").takeIf { it.isNotBlank() && it != "null" }
        val newSheetName = json.optString("newSheetName").takeIf { it.isNotBlank() && it != "null" }
        val methodology = json.optString("methodology").takeIf { it.isNotBlank() && it != "null" }

        val patches = ArrayList<AiCellPatch>()
        val patchesArr = json.optJSONArray("cellPatches")
        if (patchesArr != null) {
            for (i in 0 until patchesArr.length()) {
                val p = patchesArr.optJSONObject(i) ?: continue
                val ref = p.optString("cellRef").trim()
                if (ref.isNotEmpty()) {
                    patches.add(
                        AiCellPatch(
                            sheetName = p.optString("sheetName").takeIf { it.isNotBlank() && it != "null" } ?: newSheetName,
                            cellRef = ref,
                            value = p.optString("value"),
                            isBold = p.optBoolean("isBold", false)
                        )
                    )
                }
            }
        }

        return AiAssistantResponse(
            answer = answer,
            modeUsed = resolvedMode,
            suggestedFormula = suggestedFormula,
            targetCell = targetCell,
            newSheetName = newSheetName,
            cellPatches = patches,
            chartSpec = json.optJSONObject("chartSpec")?.let { parseChartSpec(it) },
            keyFindings = json.optStringList("keyFindings"),
            methodology = methodology,
            assumptions = json.optStringList("assumptions"),
            trends = json.optStringList("trends"),
            recommendations = json.optStringList("recommendations")
        )
    }

    suspend fun generateFormula(
        instruction: String,
        workbook: Workbook,
        activeCell: CellAddress,
        selectedRange: CellRange?,
        requestedMode: AiMode = AiMode.FAST
    ): FormulaSuggestionResult {
        val resolvedMode = if (requestedMode == AiMode.AUTO) AiMode.FAST else requestedMode
        val contextSnapshot = buildWorkbookContext(workbook, activeCell, selectedRange, includeAllSheets = false)
        val prompt = """
            $contextSnapshot

            TASK: Generate a single valid GRIDMIND Excel formula for cell ${activeCell.toA1()} based on:
            "$instruction"
        """.trimIndent()

        val jsonText = runWithModeAndFallback(resolvedMode, fastFormulaModel, advancedFormulaModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                currentCoroutineContext().ensureActive()
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) throw IllegalStateException("AI returned an empty formula response.")
        val json = JSONObject(jsonText)
        val rawFormula = json.optString("formula").trim()
        val formula = if (rawFormula.startsWith("=")) rawFormula else "=$rawFormula"
        val explanation = json.optString("explanation").ifBlank { "Formula for ${activeCell.toA1()}" }
        return FormulaSuggestionResult(formula = formula, explanation = explanation)
    }

    suspend fun analyzeAndGenerateChart(
        workbook: Workbook,
        activeCell: CellAddress,
        selectedRange: CellRange?,
        preferredType: ChartType?,
        requestedMode: AiMode = AiMode.ADVANCED
    ): ChartAnalysisResult {
        val resolvedMode = if (requestedMode == AiMode.AUTO) AiMode.ADVANCED else requestedMode
        val contextSnapshot = buildWorkbookContext(workbook, activeCell, selectedRange, includeAllSheets = true)
        val typeHint = preferredType?.let { "Prefer chartType = ${it.name} if appropriate." }.orEmpty()
        val prompt = """
            $contextSnapshot

            TASK: Analyze the workbook data, summarize key quantitative findings, and output a ChartSpec with matching labels and numeric values. $typeHint
        """.trimIndent()

        val jsonText = runWithModeAndFallback(resolvedMode, fastChartModel, advancedChartModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                currentCoroutineContext().ensureActive()
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) throw IllegalStateException("AI returned an empty chart response.")
        val json = JSONObject(jsonText)
        val insights = json.optString("insights").ifBlank { "Chart generated from spreadsheet data." }
        val chartObj = json.optJSONObject("chartSpec")
            ?: throw IllegalStateException("AI response did not include chartSpec.")
        val chartSpec = parseChartSpec(chartObj)
            ?: throw IllegalStateException("Chart contained no numeric data points.")
        return ChartAnalysisResult(insights = insights, chartSpec = chartSpec)
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun parseChartSpec(obj: JSONObject): ChartSpec? {
        val title = obj.optString("title").ifBlank { "Spreadsheet Chart" }
        val subtitle = obj.optString("subtitle")
        val typeStr = obj.optString("chartType").uppercase()
        val chartType = ChartType.entries.firstOrNull { it.name == typeStr } ?: ChartType.BAR
        val labelsArr = obj.optJSONArray("labels") ?: return null
        val valuesArr = obj.optJSONArray("values") ?: return null
        val count = minOf(labelsArr.length(), valuesArr.length())
        if (count == 0) return null

        val labels = (0 until count).map { labelsArr.optString(it, "Item ${it + 1}") }
        val values = (0 until count).map { valuesArr.optDouble(it, 0.0) }
        val seriesName = obj.optString("seriesName").ifBlank { "Value" }

        return ChartSpec(
            title = title,
            subtitle = subtitle,
            chartType = chartType,
            labels = labels,
            values = values,
            seriesName = seriesName
        )
    }

    private fun buildWorkbookContext(
        workbook: Workbook,
        activeCell: CellAddress,
        selectedRange: CellRange?,
        includeAllSheets: Boolean
    ): String = buildString {
        appendLine("WORKBOOK: ${workbook.name} (Sector: ${workbook.sector})")
        appendLine("SHEETS: ${workbook.sheets.joinToString(", ") { it.name }}")
        if (workbook.namedRanges.isNotEmpty()) {
            appendLine("NAMED RANGES: ${workbook.namedRanges.entries.joinToString(", ") { "${it.key}=${it.value}" }}")
        }
        appendLine("ACTIVE SHEET: ${workbook.activeSheet.name}")
        appendLine("ACTIVE CELL: ${activeCell.toA1()}")
        if (selectedRange != null && !selectedRange.isSingleCell) {
            appendLine("SELECTED RANGE: ${selectedRange.toA1()}")
        }

        val targetSheets = if (includeAllSheets) workbook.sheets.take(4) else listOf(workbook.activeSheet)
        for (sheet in targetSheets) {
            appendLine("--- SHEET: ${sheet.name} ---")
            val entries = sheet.cells.entries
                .filter { it.value.rawInput.isNotBlank() }
                .mapNotNull { (key, cell) -> CellAddress.fromKey(key)?.let { it to cell } }
                .sortedWith(compareBy({ it.first.row }, { it.first.col }))
                .take(if (includeAllSheets) 160 else 220)

            if (entries.isEmpty()) {
                appendLine("(Empty)")
            } else {
                for ((addr, cell) in entries) {
                    if (cell.isFormula) {
                        appendLine("  ${addr.toA1()}: ${cell.rawInput} -> ${cell.computedValue}")
                    } else {
                        appendLine("  ${addr.toA1()}: ${cell.rawInput}")
                    }
                }
            }
        }
    }
}
