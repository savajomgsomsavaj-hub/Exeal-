package com.example.data.local

import com.example.model.CellAlignment
import com.example.model.CellData
import com.example.model.CellFormat
import com.example.model.ConditionalOp
import com.example.model.ConditionalRule
import com.example.model.DataValidationRule
import com.example.model.MergedRegion
import com.example.model.NumberFormatType
import com.example.model.SheetData
import com.example.model.ValidationType
import com.example.model.Workbook
import org.json.JSONArray
import org.json.JSONObject

data class DeserializedWorkbookPayload(
    val sheets: List<SheetData>,
    val namedRanges: Map<String, String>,
    val activeSheetIndex: Int = 0
)

object WorkbookSerializer {

    fun serializePayload(workbook: Workbook): String {
        val root = JSONObject()
        root.put("activeSheetIndex", workbook.activeSheetIndex)

        val namedObj = JSONObject()
        workbook.namedRanges.forEach { (k, v) -> namedObj.put(k, v) }
        root.put("namedRanges", namedObj)

        val sheetsArr = JSONArray()
        for (sheet in workbook.sheets) {
            val sObj = JSONObject()
            sObj.put("id", sheet.id)
            sObj.put("name", sheet.name)
            sObj.put("rows", sheet.rowCount)
            sObj.put("cols", sheet.colCount)
            sObj.put("frozenRows", sheet.frozenRows)
            sObj.put("frozenCols", sheet.frozenCols)

            if (sheet.hiddenRows.isNotEmpty()) {
                sObj.put("hiddenRows", JSONArray(sheet.hiddenRows.toList()))
            }
            if (sheet.hiddenCols.isNotEmpty()) {
                sObj.put("hiddenCols", JSONArray(sheet.hiddenCols.toList()))
            }
            if (sheet.colWidthsDp.isNotEmpty()) {
                val cw = JSONObject()
                sheet.colWidthsDp.forEach { (c, w) -> cw.put(c.toString(), w.toDouble()) }
                sObj.put("colWidthsDp", cw)
            }
            if (sheet.rowHeightsDp.isNotEmpty()) {
                val rh = JSONObject()
                sheet.rowHeightsDp.forEach { (r, h) -> rh.put(r.toString(), h.toDouble()) }
                sObj.put("rowHeightsDp", rh)
            }
            if (sheet.mergedRegions.isNotEmpty()) {
                val mArr = JSONArray()
                for (m in sheet.mergedRegions) {
                    mArr.put(JSONObject().apply {
                        put("sr", m.startRow)
                        put("sc", m.startCol)
                        put("er", m.endRow)
                        put("ec", m.endCol)
                    })
                }
                sObj.put("merged", mArr)
            }
            if (sheet.conditionalRules.isNotEmpty()) {
                val cArr = JSONArray()
                for (cr in sheet.conditionalRules) {
                    cArr.put(JSONObject().apply {
                        put("id", cr.id)
                        put("range", cr.rangeA1)
                        put("op", cr.op.name)
                        put("target", cr.targetValue)
                        put("bg", cr.bgColorHex)
                        put("fg", cr.textColorHex)
                    })
                }
                sObj.put("condRules", cArr)
            }
            if (sheet.validationRules.isNotEmpty()) {
                val vArr = JSONArray()
                for (vr in sheet.validationRules) {
                    vArr.put(JSONObject().apply {
                        put("range", vr.rangeA1)
                        put("type", vr.type.name)
                        vr.minVal?.let { put("min", it) }
                        vr.maxVal?.let { put("max", it) }
                        if (vr.options.isNotEmpty()) put("opts", JSONArray(vr.options))
                    })
                }
                sObj.put("valRules", vArr)
            }

            val cellsObj = JSONObject()
            for ((key, cell) in sheet.cells) {
                val hasCustomFmt = cell.format != CellFormat()
                if (cell.rawInput.isEmpty() && !cell.isBold && !hasCustomFmt) continue
                val cObj = JSONObject().apply {
                    put("raw", cell.rawInput)
                    put("val", cell.computedValue)
                    if (cell.isFormula) put("formula", true)
                    if (cell.isError) put("err", true)
                    if (cell.isBold) put("bold", true)
                    if (cell.numericValue != null && cell.numericValue.isFinite()) {
                        put("num", cell.numericValue)
                    }
                    if (hasCustomFmt) {
                        val f = cell.format
                        val fObj = JSONObject().apply {
                            if (f.bold) put("b", true)
                            if (f.italic) put("i", true)
                            if (f.underline) put("u", true)
                            if (f.fontSizeSp != 13) put("fs", f.fontSizeSp)
                            f.textColorHex?.let { put("tc", it) }
                            f.bgColorHex?.let { put("bg", it) }
                            if (f.hasBorder) put("bd", true)
                            if (f.alignment != CellAlignment.AUTO) put("al", f.alignment.name)
                            if (f.numberFormat != NumberFormatType.GENERAL) put("nf", f.numberFormat.name)
                            if (f.wrapText) put("wt", true)
                        }
                        put("fmt", fObj)
                    }
                }
                cellsObj.put(key, cObj)
            }
            sObj.put("cells", cellsObj)
            sheetsArr.put(sObj)
        }
        root.put("sheets", sheetsArr)
        return root.toString()
    }

    fun deserializePayload(json: String): DeserializedWorkbookPayload {
        val trimmed = json.trim()
        val root: JSONObject
        val sheetsArr: JSONArray
        if (trimmed.startsWith("[")) {
            sheetsArr = JSONArray(trimmed)
            root = JSONObject()
        } else {
            root = JSONObject(trimmed)
            sheetsArr = root.optJSONArray("sheets") ?: JSONArray()
        }

        val namedRanges = LinkedHashMap<String, String>()
        root.optJSONObject("namedRanges")?.let { nObj ->
            val keys = nObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                namedRanges[k] = nObj.optString(k)
            }
        }

        val sheets = ArrayList<SheetData>(sheetsArr.length())
        for (i in 0 until sheetsArr.length()) {
            val sObj = sheetsArr.getJSONObject(i)
            val cellsObj = sObj.optJSONObject("cells") ?: JSONObject()
            val cellMap = HashMap<String, CellData>(cellsObj.length())
            val keys = cellsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val cObj = cellsObj.getJSONObject(key)
                val fObj = cObj.optJSONObject("fmt")
                val fmt = if (fObj != null) {
                    CellFormat(
                        bold = fObj.optBoolean("b", false),
                        italic = fObj.optBoolean("i", false),
                        underline = fObj.optBoolean("u", false),
                        fontSizeSp = fObj.optInt("fs", 13),
                        textColorHex = fObj.optString("tc").takeIf { it.isNotBlank() },
                        bgColorHex = fObj.optString("bg").takeIf { it.isNotBlank() },
                        hasBorder = fObj.optBoolean("bd", false),
                        alignment = CellAlignment.entries.firstOrNull { it.name == fObj.optString("al") }
                            ?: CellAlignment.AUTO,
                        numberFormat = NumberFormatType.entries.firstOrNull { it.name == fObj.optString("nf") }
                            ?: NumberFormatType.GENERAL,
                        wrapText = fObj.optBoolean("wt", false)
                    )
                } else {
                    CellFormat(bold = cObj.optBoolean("bold", false))
                }
                cellMap[key] = CellData(
                    rawInput = cObj.optString("raw", ""),
                    computedValue = cObj.optString("val", ""),
                    isFormula = cObj.optBoolean("formula", false),
                    isError = cObj.optBoolean("err", false),
                    isBold = cObj.optBoolean("bold", false) || fmt.bold,
                    numericValue = if (cObj.has("num") && !cObj.isNull("num")) cObj.getDouble("num") else null,
                    format = fmt
                )
            }

            val hiddenRows = HashSet<Int>()
            sObj.optJSONArray("hiddenRows")?.let { arr ->
                for (j in 0 until arr.length()) hiddenRows.add(arr.optInt(j))
            }
            val hiddenCols = HashSet<Int>()
            sObj.optJSONArray("hiddenCols")?.let { arr ->
                for (j in 0 until arr.length()) hiddenCols.add(arr.optInt(j))
            }
            val colWidths = HashMap<Int, Float>()
            sObj.optJSONObject("colWidthsDp")?.let { cw ->
                val ck = cw.keys()
                while (ck.hasNext()) {
                    val colStr = ck.next()
                    colStr.toIntOrNull()?.let { colWidths[it] = cw.optDouble(colStr, 104.0).toFloat() }
                }
            }
            val rowHeights = HashMap<Int, Float>()
            sObj.optJSONObject("rowHeightsDp")?.let { rh ->
                val rk = rh.keys()
                while (rk.hasNext()) {
                    val rowStr = rk.next()
                    rowStr.toIntOrNull()?.let { rowHeights[it] = rh.optDouble(rowStr, 40.0).toFloat() }
                }
            }
            val merged = ArrayList<MergedRegion>()
            sObj.optJSONArray("merged")?.let { mArr ->
                for (j in 0 until mArr.length()) {
                    val m = mArr.optJSONObject(j) ?: continue
                    merged.add(
                        MergedRegion(
                            startRow = m.optInt("sr"),
                            startCol = m.optInt("sc"),
                            endRow = m.optInt("er"),
                            endCol = m.optInt("ec")
                        )
                    )
                }
            }
            val condRules = ArrayList<ConditionalRule>()
            sObj.optJSONArray("condRules")?.let { cArr ->
                for (j in 0 until cArr.length()) {
                    val cr = cArr.optJSONObject(j) ?: continue
                    val op = ConditionalOp.entries.firstOrNull { it.name == cr.optString("op") } ?: continue
                    condRules.add(
                        ConditionalRule(
                            id = cr.optString("id"),
                            rangeA1 = cr.optString("range"),
                            op = op,
                            targetValue = cr.optString("target"),
                            bgColorHex = cr.optString("bg", "#DCFCE7"),
                            textColorHex = cr.optString("fg", "#14532D")
                        )
                    )
                }
            }
            val valRules = ArrayList<DataValidationRule>()
            sObj.optJSONArray("valRules")?.let { vArr ->
                for (j in 0 until vArr.length()) {
                    val vr = vArr.optJSONObject(j) ?: continue
                    val type = ValidationType.entries.firstOrNull { it.name == vr.optString("type") } ?: continue
                    val optsArr = vr.optJSONArray("opts")
                    val opts = if (optsArr != null) {
                        (0 until optsArr.length()).map { optsArr.optString(it) }
                    } else emptyList()
                    valRules.add(
                        DataValidationRule(
                            rangeA1 = vr.optString("range"),
                            type = type,
                            minVal = if (vr.has("min") && !vr.isNull("min")) vr.optDouble("min") else null,
                            maxVal = if (vr.has("max") && !vr.isNull("max")) vr.optDouble("max") else null,
                            options = opts
                        )
                    )
                }
            }

            sheets.add(
                SheetData(
                    id = sObj.optString("id", "sheet_${i + 1}"),
                    name = sObj.optString("name", "Sheet${i + 1}"),
                    rowCount = sObj.optInt("rows", 35),
                    colCount = sObj.optInt("cols", 12),
                    cells = cellMap,
                    colWidthsDp = colWidths,
                    rowHeightsDp = rowHeights,
                    mergedRegions = merged,
                    frozenRows = sObj.optInt("frozenRows", 0),
                    frozenCols = sObj.optInt("frozenCols", 0),
                    hiddenRows = hiddenRows,
                    hiddenCols = hiddenCols,
                    conditionalRules = condRules,
                    validationRules = valRules
                )
            )
        }

        return DeserializedWorkbookPayload(
            sheets = sheets.ifEmpty { listOf(SheetData(id = "sheet_1", name = "Sheet1")) },
            namedRanges = namedRanges,
            activeSheetIndex = root.optInt("activeSheetIndex", 0)
        )
    }
}
