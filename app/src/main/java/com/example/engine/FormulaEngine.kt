package com.example.engine

import com.example.model.CellAddress
import com.example.model.CellData
import com.example.model.CellRange
import com.example.model.NumberFormatType
import com.example.model.SheetData
import com.example.model.Workbook
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

class FormulaEvaluationException(val errorCode: String) : Exception(errorCode)

sealed class EvalValue {
    data class Num(val value: Double, val isDateSerial: Boolean = false) : EvalValue()
    data class Str(val value: String) : EvalValue()
    data class Bool(val value: Boolean) : EvalValue()
    data object Empty : EvalValue()

    fun asNumber(): Double? = when (this) {
        is Num -> value
        is Bool -> if (value) 1.0 else 0.0
        is Str -> FormulaEngine.parseNumericOrDate(value)
        Empty -> 0.0
    }

    fun asStrictNumber(): Double? = when (this) {
        is Num -> value
        is Str -> value.trim().replace(",", "").replace("$", "").let {
            if (it.endsWith("%")) it.dropLast(1).toDoubleOrNull()?.div(100.0) else it.toDoubleOrNull()
        }
        else -> null
    }

    fun asDisplayString(): String = when (this) {
        is Num -> if (isDateSerial) FormulaEngine.serialToDateString(value) else FormulaEngine.formatNumber(value)
        is Str -> value
        is Bool -> if (value) "TRUE" else "FALSE"
        Empty -> ""
    }

    fun asBoolean(): Boolean = when (this) {
        is Bool -> value
        is Num -> value != 0.0
        is Str -> value.equals("TRUE", ignoreCase = true)
        Empty -> false
    }
}

object FormulaEngine {

    private const val MS_PER_DAY = 86_400_000L

    private fun epochUtcMillis(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
        return cal.timeInMillis
    }

    fun recalculateWorkbook(workbook: Workbook): Workbook {
        val sheets = workbook.sheets
        val namedRanges = workbook.namedRanges
        val memo = HashMap<String, EvalValue>()
        val visiting = HashSet<String>()

        val updatedSheets = sheets.mapIndexed { sheetIdx, sheet ->
            val updatedCells = HashMap<String, CellData>(sheet.cells.size)
            for ((key, cell) in sheet.cells) {
                val raw = cell.rawInput
                if (raw.startsWith("=")) {
                    try {
                        val result = evaluateCell(
                            sheets = sheets,
                            sheetIdx = sheetIdx,
                            cellKey = key,
                            namedRanges = namedRanges,
                            memo = memo,
                            visiting = visiting
                        )
                        val numVal = (result as? EvalValue.Num)?.value ?: result.asStrictNumber()
                        val display = formatWithCellFormat(result, cell.format.numberFormat)
                        updatedCells[key] = cell.copy(
                            computedValue = display,
                            isFormula = true,
                            isError = false,
                            numericValue = numVal
                        )
                    } catch (e: FormulaEvaluationException) {
                        updatedCells[key] = cell.copy(
                            computedValue = e.errorCode,
                            isFormula = true,
                            isError = true,
                            numericValue = null
                        )
                    } catch (_: Exception) {
                        updatedCells[key] = cell.copy(
                            computedValue = "#ERROR!",
                            isFormula = true,
                            isError = true,
                            numericValue = null
                        )
                    }
                } else {
                    val num = parsePlainNumber(raw)
                    val evalVal = if (num != null) EvalValue.Num(num) else EvalValue.Str(raw)
                    val display = if (raw.isEmpty()) "" else formatWithCellFormat(evalVal, cell.format.numberFormat)
                    updatedCells[key] = cell.copy(
                        computedValue = display,
                        isFormula = false,
                        isError = false,
                        numericValue = num ?: parseDateSerial(raw)
                    )
                }
            }
            sheet.copy(cells = updatedCells)
        }

        return workbook.copy(sheets = updatedSheets)
    }

    fun evaluateSingleFormula(
        formula: String,
        workbook: Workbook,
        sheetIndex: Int
    ): Result<String> = runCatching {
        val memo = HashMap<String, EvalValue>()
        val visiting = HashSet<String>()
        val expr = formula.trim().removePrefix("=")
        val value = Parser(expr, workbook.sheets, sheetIndex, workbook.namedRanges, memo, visiting).parseExpression()
        value.asDisplayString()
    }

    private fun formatWithCellFormat(value: EvalValue, fmt: NumberFormatType): String {
        if (value is EvalValue.Str || value is EvalValue.Bool || value is EvalValue.Empty) {
            return value.asDisplayString()
        }
        val num = (value as EvalValue.Num).value
        if (num.isNaN() || num.isInfinite()) return "#NUM!"
        if (value.isDateSerial || fmt == NumberFormatType.DATE) {
            return serialToDateString(num)
        }
        return when (fmt) {
            NumberFormatType.GENERAL -> formatNumber(num)
            NumberFormatType.NUMBER -> NumberFormat.getNumberInstance(Locale.US).apply {
                maximumFractionDigits = 2
                minimumFractionDigits = 0
            }.format(num)
            NumberFormatType.CURRENCY -> NumberFormat.getCurrencyInstance(Locale.US).format(num)
            NumberFormatType.PERCENT -> "${formatNumber(num * 100.0)}%"
            NumberFormatType.DATE -> serialToDateString(num)
        }
    }

    private fun parsePlainNumber(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.endsWith("%")) {
            val pct = trimmed.dropLast(1).replace(",", "").toDoubleOrNull() ?: return null
            return pct / 100.0
        }
        val normalized = trimmed.replace(",", "").removePrefix("$")
        return normalized.toDoubleOrNull()
    }

    fun parseNumericOrDate(raw: String): Double? {
        parsePlainNumber(raw)?.let { return it }
        return parseDateSerial(raw)
    }

    fun parseDateSerial(raw: String): Double? {
        val trimmed = raw.trim()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) return null
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val date = fmt.parse(trimmed) ?: return null
            ((date.time - epochUtcMillis()) / MS_PER_DAY).toDouble()
        } catch (_: Exception) {
            null
        }
    }

    fun serialToDateString(serial: Double): String {
        val millis = epochUtcMillis() + serial.toLong() * MS_PER_DAY
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(millis))
    }

    private fun serialToCalendar(serial: Double): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochUtcMillis() + serial.toLong() * MS_PER_DAY
        }
    }

    private fun evaluateCell(
        sheets: List<SheetData>,
        sheetIdx: Int,
        cellKey: String,
        namedRanges: Map<String, String>,
        memo: MutableMap<String, EvalValue>,
        visiting: MutableSet<String>
    ): EvalValue {
        val fullKey = "$sheetIdx:$cellKey"
        memo[fullKey]?.let { return it }
        if (!visiting.add(fullKey)) {
            throw FormulaEvaluationException("#CIRC!")
        }

        try {
            val sheet = sheets.getOrNull(sheetIdx) ?: throw FormulaEvaluationException("#REF!")
            val cell = sheet.cells[cellKey]
            val value = if (cell == null || cell.rawInput.isEmpty()) {
                EvalValue.Empty
            } else if (cell.rawInput.startsWith("=")) {
                val expr = cell.rawInput.substring(1).trim()
                if (expr.isEmpty()) EvalValue.Empty
                else Parser(expr, sheets, sheetIdx, namedRanges, memo, visiting).parseExpression()
            } else {
                val num = parsePlainNumber(cell.rawInput)
                if (num != null) EvalValue.Num(num)
                else if (cell.rawInput.equals("TRUE", ignoreCase = true)) EvalValue.Bool(true)
                else if (cell.rawInput.equals("FALSE", ignoreCase = true)) EvalValue.Bool(false)
                else EvalValue.Str(cell.rawInput)
            }
            memo[fullKey] = value
            return value
        } finally {
            visiting.remove(fullKey)
        }
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "#NUM!"
        val roundedZero = if (abs(value) < 1e-12) 0.0 else value
        val bd = BigDecimal.valueOf(roundedZero).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = bd.toPlainString()
        return if (plain == "-0") "0" else plain
    }

    private sealed class Token {
        data class Number(val value: Double) : Token()
        data class Str(val value: String) : Token()
        data class Ident(val value: String) : Token()
        data class Op(val value: String) : Token()
        data object LParen : Token()
        data object RParen : Token()
        data object Comma : Token()
        data object Colon : Token()
        data object Bang : Token()
        data object Eof : Token()
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = ArrayList<Token>()
        var i = 0
        val len = input.length
        while (i < len) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' -> { tokens.add(Token.LParen); i++ }
                ch == ')' -> { tokens.add(Token.RParen); i++ }
                ch == ',' || ch == ';' -> { tokens.add(Token.Comma); i++ }
                ch == ':' -> { tokens.add(Token.Colon); i++ }
                ch == '!' && !(i + 1 < len && input[i + 1] == '=') -> { tokens.add(Token.Bang); i++ }
                ch == '!' && i + 1 < len && input[i + 1] == '=' -> { tokens.add(Token.Op("!=")); i += 2 }
                ch == '"' -> {
                    i++
                    val sb = StringBuilder()
                    while (i < len && input[i] != '"') {
                        sb.append(input[i])
                        i++
                    }
                    if (i < len && input[i] == '"') i++
                    tokens.add(Token.Str(sb.toString()))
                }
                ch == '\'' -> {
                    i++
                    val sb = StringBuilder()
                    while (i < len && input[i] != '\'') {
                        sb.append(input[i])
                        i++
                    }
                    if (i < len && input[i] == '\'') i++
                    tokens.add(Token.Ident(sb.toString()))
                }
                ch == '<' || ch == '>' || ch == '=' -> {
                    if (i + 1 < len) {
                        val two = input.substring(i, i + 2)
                        if (two == "<=" || two == ">=" || two == "<>" || two == "==") {
                            tokens.add(Token.Op(two))
                            i += 2
                            continue
                        }
                    }
                    tokens.add(Token.Op(ch.toString()))
                    i++
                }
                ch in "+-*/^&" -> {
                    tokens.add(Token.Op(ch.toString()))
                    i++
                }
                ch.isDigit() || (ch == '.' && i + 1 < len && input[i + 1].isDigit()) -> {
                    val start = i
                    while (i < len && (input[i].isDigit() || input[i] == '.')) i++
                    var num = input.substring(start, i).toDoubleOrNull()
                        ?: throw FormulaEvaluationException("#ERROR!")
                    if (i < len && input[i] == '%') {
                        num /= 100.0
                        i++
                    }
                    tokens.add(Token.Number(num))
                }
                ch.isLetter() || ch == '$' || ch == '_' -> {
                    val start = i
                    while (i < len && (input[i].isLetterOrDigit() || input[i] == '$' || input[i] == '_')) {
                        i++
                    }
                    tokens.add(Token.Ident(input.substring(start, i)))
                }
                else -> throw FormulaEvaluationException("#ERROR!")
            }
        }
        tokens.add(Token.Eof)
        return tokens
    }

    private data class GridSlice(
        val sheetIdx: Int,
        val minRow: Int,
        val maxRow: Int,
        val minCol: Int,
        val maxCol: Int
    ) {
        val rowCount: Int get() = maxRow - minRow + 1
        val colCount: Int get() = maxCol - minCol + 1

        fun flatValues(
            sheets: List<SheetData>,
            namedRanges: Map<String, String>,
            memo: MutableMap<String, EvalValue>,
            visiting: MutableSet<String>
        ): List<EvalValue> = buildList {
            for (r in minRow..maxRow) {
                for (c in minCol..maxCol) {
                    add(evaluateCell(sheets, sheetIdx, "$r,$c", namedRanges, memo, visiting))
                }
            }
        }
    }

    private class Parser(
        expr: String,
        private val sheets: List<SheetData>,
        private val currentSheetIdx: Int,
        private val namedRanges: Map<String, String>,
        private val memo: MutableMap<String, EvalValue>,
        private val visiting: MutableSet<String>
    ) {
        private val tokens = tokenize(expr)
        private var pos = 0

        private fun peek(): Token = tokens.getOrElse(pos) { Token.Eof }
        private fun peekNext(): Token = tokens.getOrElse(pos + 1) { Token.Eof }
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): EvalValue = parseComparison()

        private fun parseComparison(): EvalValue {
            var left = parseConcat()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && tok.value in setOf("=", "==", "<>", "!=", "<", ">", "<=", ">=")) {
                    consume()
                    val right = parseConcat()
                    left = EvalValue.Bool(compareValues(left, right, tok.value))
                } else break
            }
            return left
        }

        private fun parseConcat(): EvalValue {
            var left = parseAddSub()
            while (peek() == Token.Op("&")) {
                consume()
                val right = parseAddSub()
                left = EvalValue.Str(left.asDisplayString() + right.asDisplayString())
            }
            return left
        }

        private fun parseAddSub(): EvalValue {
            var left = parseMulDiv()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.value == "+" || tok.value == "-")) {
                    consume()
                    val right = parseMulDiv()
                    val l = left.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val r = right.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val isDate = (left as? EvalValue.Num)?.isDateSerial == true
                    left = EvalValue.Num(if (tok.value == "+") l + r else l - r, isDateSerial = isDate)
                } else break
            }
            return left
        }

        private fun parseMulDiv(): EvalValue {
            var left = parsePower()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.value == "*" || tok.value == "/")) {
                    consume()
                    val right = parsePower()
                    val l = left.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val r = right.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    if (tok.value == "/") {
                        if (abs(r) < 1e-15) throw FormulaEvaluationException("#DIV/0!")
                        left = EvalValue.Num(l / r)
                    } else {
                        left = EvalValue.Num(l * r)
                    }
                } else break
            }
            return left
        }

        private fun parsePower(): EvalValue {
            var left = parseUnary()
            if (peek() == Token.Op("^")) {
                consume()
                val right = parsePower()
                val l = left.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                val r = right.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                left = EvalValue.Num(l.pow(r))
            }
            return left
        }

        private fun parseUnary(): EvalValue {
            val tok = peek()
            if (tok == Token.Op("-")) {
                consume()
                val v = parseUnary().asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                return EvalValue.Num(-v)
            }
            if (tok == Token.Op("+")) {
                consume()
                val v = parseUnary().asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                return EvalValue.Num(v)
            }
            return parsePrimary()
        }

        private fun parsePrimary(): EvalValue {
            return when (val tok = peek()) {
                is Token.Number -> { consume(); EvalValue.Num(tok.value) }
                is Token.Str -> { consume(); EvalValue.Str(tok.value) }
                is Token.LParen -> {
                    consume()
                    val v = parseExpression()
                    if (peek() != Token.RParen) throw FormulaEvaluationException("#ERROR!")
                    consume()
                    v
                }
                is Token.Ident -> {
                    if (peekNext() == Token.Bang) {
                        val sheetName = (consume() as Token.Ident).value
                        consume()
                        val targetIdx = sheets.indexOfFirst { it.name.equals(sheetName, ignoreCase = true) }
                        if (targetIdx < 0) throw FormulaEvaluationException("#REF!")
                        val cellTok = peek() as? Token.Ident ?: throw FormulaEvaluationException("#REF!")
                        consume()
                        val addr = CellAddress.parseA1(cellTok.value) ?: throw FormulaEvaluationException("#REF!")
                        return evaluateCell(sheets, targetIdx, addr.key, namedRanges, memo, visiting)
                    }
                    if (peekNext() == Token.LParen) {
                        val fnName = (consume() as Token.Ident).value.uppercase()
                        return evaluateFunction(fnName)
                    }
                    if (tok.value.equals("TRUE", ignoreCase = true)) { consume(); return EvalValue.Bool(true) }
                    if (tok.value.equals("FALSE", ignoreCase = true)) { consume(); return EvalValue.Bool(false) }

                    consume()
                    // Named range lookup (single cell)
                    val namedTarget = namedRanges.entries.firstOrNull { it.key.equals(tok.value, ignoreCase = true) }?.value
                    if (namedTarget != null) {
                        val slice = resolveNamedSlice(namedTarget)
                        return evaluateCell(sheets, slice.sheetIdx, "${slice.minRow},${slice.minCol}", namedRanges, memo, visiting)
                    }

                    val addr = CellAddress.parseA1(tok.value) ?: throw FormulaEvaluationException("#NAME?")
                    evaluateCell(sheets, currentSheetIdx, addr.key, namedRanges, memo, visiting)
                }
                else -> throw FormulaEvaluationException("#ERROR!")
            }
        }

        private fun resolveNamedSlice(ref: String): GridSlice {
            val trimmed = ref.trim()
            val (sheetIdx, a1Part) = if ("!" in trimmed) {
                val sName = trimmed.substringBefore("!").trim('\'')
                val idx = sheets.indexOfFirst { it.name.equals(sName, ignoreCase = true) }
                if (idx < 0) throw FormulaEvaluationException("#REF!")
                idx to trimmed.substringAfter("!")
            } else {
                currentSheetIdx to trimmed
            }
            val r = CellRange.parseA1Range(a1Part) ?: throw FormulaEvaluationException("#REF!")
            return GridSlice(sheetIdx, r.minRow, r.maxRow, r.minCol, r.maxCol)
        }

        private fun tryParseSliceArg(): GridSlice? {
            val savedPos = pos
            val tok = peek()
            if (tok is Token.Ident) {
                // Sheet!A1:B5
                if (peekNext() == Token.Bang && tokens.getOrElse(pos + 3) { Token.Eof } == Token.Colon) {
                    val sheetName = (consume() as Token.Ident).value
                    consume() // !
                    val targetIdx = sheets.indexOfFirst { it.name.equals(sheetName, ignoreCase = true) }
                    if (targetIdx < 0) throw FormulaEvaluationException("#REF!")
                    val sTok = consume() as? Token.Ident ?: throw FormulaEvaluationException("#REF!")
                    consume() // :
                    val eTok = consume() as? Token.Ident ?: throw FormulaEvaluationException("#REF!")
                    val s = CellAddress.parseA1(sTok.value) ?: throw FormulaEvaluationException("#REF!")
                    val e = CellAddress.parseA1(eTok.value) ?: throw FormulaEvaluationException("#REF!")
                    return GridSlice(targetIdx, minOf(s.row, e.row), maxOf(s.row, e.row), minOf(s.col, e.col), maxOf(s.col, e.col))
                }
                // A1:B5
                if (peekNext() == Token.Colon) {
                    val sTok = (consume() as Token.Ident).value
                    consume() // :
                    val eTok = (consume() as? Token.Ident)?.value ?: throw FormulaEvaluationException("#REF!")
                    val s = CellAddress.parseA1(sTok) ?: throw FormulaEvaluationException("#REF!")
                    val e = CellAddress.parseA1(eTok) ?: throw FormulaEvaluationException("#REF!")
                    return GridSlice(currentSheetIdx, minOf(s.row, e.row), maxOf(s.row, e.row), minOf(s.col, e.col), maxOf(s.col, e.col))
                }
                // Named range
                val named = namedRanges.entries.firstOrNull { it.key.equals(tok.value, ignoreCase = true) }?.value
                if (named != null && (peekNext() == Token.Comma || peekNext() == Token.RParen)) {
                    consume()
                    return resolveNamedSlice(named)
                }
            }
            pos = savedPos
            return null
        }

        private fun skipToMatchingRParen() {
            var depth = 1
            while (depth > 0 && peek() != Token.Eof) {
                when (consume()) {
                    Token.LParen -> depth++
                    Token.RParen -> depth--
                    else -> {}
                }
            }
        }

        private fun evaluateFunction(name: String): EvalValue {
            consume() // '('

            // Special lazy/error-catching functions
            when (name) {
                "IF" -> {
                    val cond = parseExpression()
                    val tVal = if (peek() == Token.Comma) { consume(); parseExpression() } else EvalValue.Bool(true)
                    val fVal = if (peek() == Token.Comma) { consume(); parseExpression() } else EvalValue.Bool(false)
                    if (peek() != Token.RParen) throw FormulaEvaluationException("#ERROR!")
                    consume()
                    return if (cond.asBoolean()) tVal else fVal
                }
                "IFS" -> {
                    var result: EvalValue? = null
                    while (peek() != Token.RParen && peek() != Token.Eof) {
                        val cond = parseExpression()
                        if (peek() != Token.Comma) throw FormulaEvaluationException("#ERROR!")
                        consume()
                        val valExpr = parseExpression()
                        if (result == null && cond.asBoolean()) {
                            result = valExpr
                        }
                        if (peek() == Token.Comma) consume() else break
                    }
                    if (peek() != Token.RParen) throw FormulaEvaluationException("#ERROR!")
                    consume()
                    return result ?: throw FormulaEvaluationException("#N/A")
                }
                "IFERROR" -> {
                    val primary = try {
                        val v = parseExpression()
                        if (v is EvalValue.Str && v.value.startsWith("#")) throw FormulaEvaluationException(v.value)
                        v to false
                    } catch (_: FormulaEvaluationException) {
                        // Advance to comma separating fallback arg
                        var depth = 0
                        while (peek() != Token.Eof) {
                            val t = peek()
                            if (t == Token.LParen) depth++
                            else if (t == Token.RParen) {
                                if (depth == 0) break
                                depth--
                            } else if (t == Token.Comma && depth == 0) break
                            consume()
                        }
                        EvalValue.Empty to true
                    }
                    return if (peek() == Token.Comma) {
                        consume()
                        val fallback = parseExpression()
                        if (peek() != Token.RParen) throw FormulaEvaluationException("#ERROR!")
                        consume()
                        if (primary.second) fallback else primary.first
                    } else {
                        if (peek() != Token.RParen) throw FormulaEvaluationException("#ERROR!")
                        consume()
                        primary.first
                    }
                }
            }

            // Range-aware functions (lookup, conditional aggregates, financial)
            if (name in setOf("COUNTIF", "COUNTIFS", "SUMIF", "SUMIFS", "VLOOKUP", "HLOOKUP", "XLOOKUP", "INDEX", "MATCH", "NPV", "IRR")) {
                return evaluateStructuredFunction(name)
            }

            val args = ArrayList<EvalValue>()
            if (peek() != Token.RParen) {
                while (true) {
                    val slice = tryParseSliceArg()
                    if (slice != null) {
                        args.addAll(slice.flatValues(sheets, namedRanges, memo, visiting))
                    } else {
                        args.add(parseExpression())
                    }
                    if (peek() == Token.Comma) consume() else break
                }
            }
            if (peek() != Token.RParen) throw FormulaEvaluationException("#ERROR!")
            consume()

            return when (name) {
                "SUM" -> EvalValue.Num(args.mapNotNull { it.asStrictNumber() }.sum())
                "AVERAGE", "AVG" -> {
                    val nums = args.mapNotNull { it.asStrictNumber() }
                    if (nums.isEmpty()) throw FormulaEvaluationException("#DIV/0!")
                    EvalValue.Num(nums.average())
                }
                "COUNT" -> EvalValue.Num(args.count { it.asStrictNumber() != null }.toDouble())
                "COUNTA" -> EvalValue.Num(args.count { it !is EvalValue.Empty && it.asDisplayString().isNotEmpty() }.toDouble())
                "MIN" -> EvalValue.Num(args.mapNotNull { it.asStrictNumber() }.minOrNull() ?: 0.0)
                "MAX" -> EvalValue.Num(args.mapNotNull { it.asStrictNumber() }.maxOrNull() ?: 0.0)
                "PRODUCT" -> {
                    val nums = args.mapNotNull { it.asStrictNumber() }
                    EvalValue.Num(if (nums.isEmpty()) 0.0 else nums.fold(1.0) { acc, v -> acc * v })
                }
                "MEDIAN" -> {
                    val nums = args.mapNotNull { it.asStrictNumber() }.sorted()
                    if (nums.isEmpty()) throw FormulaEvaluationException("#NUM!")
                    val mid = nums.size / 2
                    EvalValue.Num(if (nums.size % 2 == 0) (nums[mid - 1] + nums[mid]) / 2.0 else nums[mid])
                }
                "AND" -> EvalValue.Bool(args.isNotEmpty() && args.all { it.asBoolean() })
                "OR" -> EvalValue.Bool(args.any { it.asBoolean() })
                "NOT" -> EvalValue.Bool(!(args.firstOrNull()?.asBoolean() ?: false))
                "ABS" -> EvalValue.Num(abs(args.firstOrNull()?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")))
                "ROUND" -> {
                    val n = args.getOrNull(0)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val d = args.getOrNull(1)?.asNumber()?.toInt() ?: 0
                    val f = 10.0.pow(d.coerceIn(0, 8))
                    EvalValue.Num(round(n * f) / f)
                }
                "CONCAT", "CONCATENATE" -> EvalValue.Str(args.joinToString("") { it.asDisplayString() })
                "LEFT" -> {
                    val s = args.getOrNull(0)?.asDisplayString().orEmpty()
                    val n = (args.getOrNull(1)?.asNumber()?.toInt() ?: 1).coerceAtLeast(0)
                    EvalValue.Str(s.take(n))
                }
                "RIGHT" -> {
                    val s = args.getOrNull(0)?.asDisplayString().orEmpty()
                    val n = (args.getOrNull(1)?.asNumber()?.toInt() ?: 1).coerceAtLeast(0)
                    EvalValue.Str(s.takeLast(n))
                }
                "MID" -> {
                    val s = args.getOrNull(0)?.asDisplayString().orEmpty()
                    val start = (args.getOrNull(1)?.asNumber()?.toInt() ?: 1).coerceAtLeast(1) - 1
                    val len = (args.getOrNull(2)?.asNumber()?.toInt() ?: 0).coerceAtLeast(0)
                    if (start >= s.length) EvalValue.Str("") else EvalValue.Str(s.substring(start, (start + len).coerceAtMost(s.length)))
                }
                "LEN" -> EvalValue.Num(args.getOrNull(0)?.asDisplayString()?.length?.toDouble() ?: 0.0)
                "TRIM" -> EvalValue.Str(args.getOrNull(0)?.asDisplayString()?.trim()?.replace(Regex("\\s+"), " ").orEmpty())
                "UPPER" -> EvalValue.Str(args.getOrNull(0)?.asDisplayString()?.uppercase().orEmpty())
                "LOWER" -> EvalValue.Str(args.getOrNull(0)?.asDisplayString()?.lowercase().orEmpty())
                "TODAY" -> {
                    val cal = Calendar.getInstance()
                    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        clear()
                        set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                    }
                    val serial = ((utc.timeInMillis - epochUtcMillis()) / MS_PER_DAY).toDouble()
                    EvalValue.Num(serial, isDateSerial = true)
                }
                "NOW" -> {
                    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    EvalValue.Str(fmt.format(Date()))
                }
                "DATE" -> {
                    val y = args.getOrNull(0)?.asNumber()?.toInt() ?: throw FormulaEvaluationException("#VALUE!")
                    val m = args.getOrNull(1)?.asNumber()?.toInt() ?: 1
                    val d = args.getOrNull(2)?.asNumber()?.toInt() ?: 1
                    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        clear()
                        set(y, m - 1, d, 0, 0, 0)
                    }
                    val serial = ((cal.timeInMillis - epochUtcMillis()) / MS_PER_DAY).toDouble()
                    EvalValue.Num(serial, isDateSerial = true)
                }
                "DAY", "MONTH", "YEAR" -> {
                    val arg = args.firstOrNull() ?: throw FormulaEvaluationException("#VALUE!")
                    val cal = when (arg) {
                        is EvalValue.Num -> serialToCalendar(arg.value)
                        is EvalValue.Str -> parseDateSerial(arg.value)?.let { serialToCalendar(it) }
                            ?: throw FormulaEvaluationException("#VALUE!")
                        else -> throw FormulaEvaluationException("#VALUE!")
                    }
                    val res = when (name) {
                        "DAY" -> cal.get(Calendar.DAY_OF_MONTH)
                        "MONTH" -> cal.get(Calendar.MONTH) + 1
                        else -> cal.get(Calendar.YEAR)
                    }
                    EvalValue.Num(res.toDouble())
                }
                "PMT" -> {
                    val rate = args.getOrNull(0)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val nper = args.getOrNull(1)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val pv = args.getOrNull(2)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val fv = args.getOrNull(3)?.asNumber() ?: 0.0
                    val type = args.getOrNull(4)?.asNumber()?.toInt() ?: 0
                    if (abs(nper) < 1e-12) throw FormulaEvaluationException("#DIV/0!")
                    val pmt = if (abs(rate) < 1e-12) {
                        -(pv + fv) / nper
                    } else {
                        val pvif = (1.0 + rate).pow(nper)
                        val rawPmt = rate * (pv * pvif + fv) / (pvif - 1.0)
                        if (type == 1) -rawPmt / (1.0 + rate) else -rawPmt
                    }
                    EvalValue.Num(pmt)
                }
                "FV" -> {
                    val rate = args.getOrNull(0)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val nper = args.getOrNull(1)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val pmt = args.getOrNull(2)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val pv = args.getOrNull(3)?.asNumber() ?: 0.0
                    val type = args.getOrNull(4)?.asNumber()?.toInt() ?: 0
                    val fv = if (abs(rate) < 1e-12) {
                        -(pv + pmt * nper)
                    } else {
                        val factor = (1.0 + rate).pow(nper)
                        val adj = if (type == 1) 1.0 + rate else 1.0
                        -(pv * factor + pmt * adj * (factor - 1.0) / rate)
                    }
                    EvalValue.Num(fv)
                }
                "PV" -> {
                    val rate = args.getOrNull(0)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val nper = args.getOrNull(1)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val pmt = args.getOrNull(2)?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val fv = args.getOrNull(3)?.asNumber() ?: 0.0
                    val type = args.getOrNull(4)?.asNumber()?.toInt() ?: 0
                    val pv = if (abs(rate) < 1e-12) {
                        -(fv + pmt * nper)
                    } else {
                        val factor = (1.0 + rate).pow(nper)
                        val adj = if (type == 1) 1.0 + rate else 1.0
                        -(fv + pmt * adj * (factor - 1.0) / rate) / factor
                    }
                    EvalValue.Num(pv)
                }
                else -> throw FormulaEvaluationException("#NAME?")
            }
        }

        private data class FnArg(val slice: GridSlice?, val value: EvalValue?)

        private fun evaluateStructuredFunction(name: String): EvalValue {
            val rawArgs = ArrayList<FnArg>()
            if (peek() != Token.RParen) {
                while (true) {
                    val slice = tryParseSliceArg()
                    if (slice != null) {
                        rawArgs.add(FnArg(slice, null))
                    } else {
                        rawArgs.add(FnArg(null, parseExpression()))
                    }
                    if (peek() == Token.Comma) consume() else break
                }
            }
            if (peek() != Token.RParen) throw FormulaEvaluationException("#ERROR!")
            consume()

            fun sliceVals(arg: FnArg?): List<EvalValue> =
                arg?.slice?.flatValues(sheets, namedRanges, memo, visiting)
                    ?: listOfNotNull(arg?.value)

            return when (name) {
                "COUNTIF" -> {
                    val vals = sliceVals(rawArgs.getOrNull(0))
                    val crit = rawArgs.getOrNull(1)?.value ?: throw FormulaEvaluationException("#VALUE!")
                    EvalValue.Num(vals.count { matchesCriteria(it, crit) }.toDouble())
                }
                "COUNTIFS" -> {
                    if (rawArgs.size < 2 || rawArgs.size % 2 != 0) throw FormulaEvaluationException("#VALUE!")
                    val pairs = rawArgs.chunked(2).map { (r, c) ->
                        sliceVals(r) to (c.value ?: throw FormulaEvaluationException("#VALUE!"))
                    }
                    val len = pairs.first().first.size
                    var count = 0
                    for (i in 0 until len) {
                        if (pairs.all { (vals, crit) -> i < vals.size && matchesCriteria(vals[i], crit) }) {
                            count++
                        }
                    }
                    EvalValue.Num(count.toDouble())
                }
                "SUMIF" -> {
                    val rangeVals = sliceVals(rawArgs.getOrNull(0))
                    val crit = rawArgs.getOrNull(1)?.value ?: throw FormulaEvaluationException("#VALUE!")
                    val sumVals = if (rawArgs.size >= 3) sliceVals(rawArgs[2]) else rangeVals
                    var total = 0.0
                    rangeVals.forEachIndexed { idx, v ->
                        if (matchesCriteria(v, crit)) {
                            total += sumVals.getOrNull(idx)?.asStrictNumber() ?: 0.0
                        }
                    }
                    EvalValue.Num(total)
                }
                "SUMIFS" -> {
                    if (rawArgs.size < 3 || (rawArgs.size - 1) % 2 != 0) throw FormulaEvaluationException("#VALUE!")
                    val sumVals = sliceVals(rawArgs[0])
                    val pairs = rawArgs.drop(1).chunked(2).map { (r, c) ->
                        sliceVals(r) to (c.value ?: throw FormulaEvaluationException("#VALUE!"))
                    }
                    var total = 0.0
                    sumVals.forEachIndexed { idx, sumCell ->
                        if (pairs.all { (vals, crit) -> idx < vals.size && matchesCriteria(vals[idx], crit) }) {
                            total += sumCell.asStrictNumber() ?: 0.0
                        }
                    }
                    EvalValue.Num(total)
                }
                "VLOOKUP" -> {
                    val lookup = rawArgs.getOrNull(0)?.value ?: throw FormulaEvaluationException("#VALUE!")
                    val table = rawArgs.getOrNull(1)?.slice ?: throw FormulaEvaluationException("#REF!")
                    val colIdx = rawArgs.getOrNull(2)?.value?.asNumber()?.toInt() ?: throw FormulaEvaluationException("#VALUE!")
                    val approx = rawArgs.getOrNull(3)?.value?.asBoolean() ?: true
                    if (colIdx < 1 || colIdx > table.colCount) throw FormulaEvaluationException("#REF!")
                    val targetCol = table.minCol + colIdx - 1
                    var bestRow = -1
                    for (r in table.minRow..table.maxRow) {
                        val keyCell = evaluateCell(sheets, table.sheetIdx, "$r,${table.minCol}", namedRanges, memo, visiting)
                        if (valuesEqual(keyCell, lookup)) {
                            return evaluateCell(sheets, table.sheetIdx, "$r,$targetCol", namedRanges, memo, visiting)
                        }
                        if (approx && compareForMatch(keyCell, lookup) <= 0) {
                            bestRow = r
                        }
                    }
                    if (approx && bestRow >= 0) {
                        evaluateCell(sheets, table.sheetIdx, "$bestRow,$targetCol", namedRanges, memo, visiting)
                    } else throw FormulaEvaluationException("#N/A")
                }
                "HLOOKUP" -> {
                    val lookup = rawArgs.getOrNull(0)?.value ?: throw FormulaEvaluationException("#VALUE!")
                    val table = rawArgs.getOrNull(1)?.slice ?: throw FormulaEvaluationException("#REF!")
                    val rowIdx = rawArgs.getOrNull(2)?.value?.asNumber()?.toInt() ?: throw FormulaEvaluationException("#VALUE!")
                    val approx = rawArgs.getOrNull(3)?.value?.asBoolean() ?: true
                    if (rowIdx < 1 || rowIdx > table.rowCount) throw FormulaEvaluationException("#REF!")
                    val targetRow = table.minRow + rowIdx - 1
                    var bestCol = -1
                    for (c in table.minCol..table.maxCol) {
                        val keyCell = evaluateCell(sheets, table.sheetIdx, "${table.minRow},$c", namedRanges, memo, visiting)
                        if (valuesEqual(keyCell, lookup)) {
                            return evaluateCell(sheets, table.sheetIdx, "$targetRow,$c", namedRanges, memo, visiting)
                        }
                        if (approx && compareForMatch(keyCell, lookup) <= 0) {
                            bestCol = c
                        }
                    }
                    if (approx && bestCol >= 0) {
                        evaluateCell(sheets, table.sheetIdx, "$targetRow,$bestCol", namedRanges, memo, visiting)
                    } else throw FormulaEvaluationException("#N/A")
                }
                "XLOOKUP" -> {
                    val lookup = rawArgs.getOrNull(0)?.value ?: throw FormulaEvaluationException("#VALUE!")
                    val lookupArr = sliceVals(rawArgs.getOrNull(1))
                    val returnArr = sliceVals(rawArgs.getOrNull(2))
                    val ifNotFound = rawArgs.getOrNull(3)?.value
                    val idx = lookupArr.indexOfFirst { valuesEqual(it, lookup) }
                    if (idx >= 0 && idx < returnArr.size) returnArr[idx]
                    else ifNotFound ?: throw FormulaEvaluationException("#N/A")
                }
                "INDEX" -> {
                    val slice = rawArgs.getOrNull(0)?.slice ?: throw FormulaEvaluationException("#REF!")
                    val rNum = rawArgs.getOrNull(1)?.value?.asNumber()?.toInt() ?: 1
                    val cNum = rawArgs.getOrNull(2)?.value?.asNumber()?.toInt() ?: 1
                    val targetR = slice.minRow + (rNum - 1)
                    val targetC = slice.minCol + (cNum - 1)
                    if (targetR !in slice.minRow..slice.maxRow || targetC !in slice.minCol..slice.maxCol) {
                        throw FormulaEvaluationException("#REF!")
                    }
                    evaluateCell(sheets, slice.sheetIdx, "$targetR,$targetC", namedRanges, memo, visiting)
                }
                "MATCH" -> {
                    val lookup = rawArgs.getOrNull(0)?.value ?: throw FormulaEvaluationException("#VALUE!")
                    val arr = sliceVals(rawArgs.getOrNull(1))
                    val matchType = rawArgs.getOrNull(2)?.value?.asNumber()?.toInt() ?: 1
                    val idx = when (matchType) {
                        0 -> arr.indexOfFirst { valuesEqual(it, lookup) }
                        1 -> arr.indexOfLast { compareForMatch(it, lookup) <= 0 }
                        else -> arr.indexOfFirst { compareForMatch(it, lookup) <= 0 }
                    }
                    if (idx < 0) throw FormulaEvaluationException("#N/A")
                    EvalValue.Num((idx + 1).toDouble())
                }
                "NPV" -> {
                    val rate = rawArgs.getOrNull(0)?.value?.asNumber() ?: throw FormulaEvaluationException("#VALUE!")
                    val cashflows = rawArgs.drop(1).flatMap { sliceVals(it) }.mapNotNull { it.asStrictNumber() }
                    var npv = 0.0
                    cashflows.forEachIndexed { i, cf ->
                        npv += cf / (1.0 + rate).pow((i + 1).toDouble())
                    }
                    EvalValue.Num(npv)
                }
                "IRR" -> {
                    val cashflows = sliceVals(rawArgs.getOrNull(0)).mapNotNull { it.asStrictNumber() }
                    if (cashflows.size < 2) throw FormulaEvaluationException("#NUM!")
                    var guess = rawArgs.getOrNull(1)?.value?.asNumber() ?: 0.1
                    for (iter in 0 until 60) {
                        var npv = 0.0
                        var dNpv = 0.0
                        cashflows.forEachIndexed { t, cf ->
                            val denom = (1.0 + guess).pow(t.toDouble())
                            if (abs(denom) < 1e-12) return@forEachIndexed
                            npv += cf / denom
                            if (t > 0) dNpv -= t * cf / (1.0 + guess).pow((t + 1).toDouble())
                        }
                        if (abs(npv) < 1e-7) return EvalValue.Num(guess)
                        if (abs(dNpv) < 1e-12) break
                        val next = guess - npv / dNpv
                        if (abs(next - guess) < 1e-7) return EvalValue.Num(next)
                        guess = next.coerceIn(-0.99, 10.0)
                    }
                    throw FormulaEvaluationException("#NUM!")
                }
                else -> throw FormulaEvaluationException("#NAME?")
            }
        }

        private fun matchesCriteria(cellVal: EvalValue, criteria: EvalValue): Boolean {
            val critStr = criteria.asDisplayString().trim()
            val opMatch = Regex("^(<=|>=|<>|!=|=|<|>)(.*)$").matchEntire(critStr)
            if (opMatch != null) {
                val op = opMatch.groupValues[1]
                val rhsRaw = opMatch.groupValues[2].trim()
                val rhsNum = parseNumericOrDate(rhsRaw)
                val rhsVal = if (rhsNum != null) EvalValue.Num(rhsNum) else EvalValue.Str(rhsRaw)
                return compareValues(cellVal, rhsVal, op)
            }
            return valuesEqual(cellVal, criteria)
        }

        private fun valuesEqual(a: EvalValue, b: EvalValue): Boolean {
            val an = a.asStrictNumber()
            val bn = b.asStrictNumber()
            if (an != null && bn != null) return abs(an - bn) < 1e-9
            return a.asDisplayString().equals(b.asDisplayString(), ignoreCase = true)
        }

        private fun compareForMatch(a: EvalValue, b: EvalValue): Int {
            val an = a.asStrictNumber()
            val bn = b.asStrictNumber()
            return if (an != null && bn != null) an.compareTo(bn)
            else a.asDisplayString().compareTo(b.asDisplayString(), ignoreCase = true)
        }

        private fun compareValues(left: EvalValue, right: EvalValue, op: String): Boolean {
            val lNum = left.asStrictNumber()
            val rNum = right.asStrictNumber()
            val cmp = if (lNum != null && rNum != null) {
                lNum.compareTo(rNum)
            } else {
                left.asDisplayString().compareTo(right.asDisplayString(), ignoreCase = true)
            }
            return when (op) {
                "=", "==" -> cmp == 0
                "<>", "!=" -> cmp != 0
                "<" -> cmp < 0
                ">" -> cmp > 0
                "<=" -> cmp <= 0
                ">=" -> cmp >= 0
                else -> false
            }
        }
    }
}
