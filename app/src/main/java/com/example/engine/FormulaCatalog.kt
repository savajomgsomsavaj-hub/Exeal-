package com.example.engine

data class FormulaDoc(
    val name: String,
    val syntax: String,
    val description: String,
    val category: String
)

object FormulaCatalog {
    val allFormulas: List<FormulaDoc> = listOf(
        FormulaDoc("SUM", "=SUM(A1:A10)", "Adds all numeric values in a range.", "Math"),
        FormulaDoc("AVERAGE", "=AVERAGE(A1:A10)", "Returns the arithmetic mean of numbers.", "Stats"),
        FormulaDoc("MIN", "=MIN(A1:A10)", "Returns the smallest number in a range.", "Stats"),
        FormulaDoc("MAX", "=MAX(A1:A10)", "Returns the largest number in a range.", "Stats"),
        FormulaDoc("COUNT", "=COUNT(A1:A10)", "Counts cells containing numbers.", "Stats"),
        FormulaDoc("COUNTA", "=COUNTA(A1:A10)", "Counts non-empty cells.", "Stats"),
        FormulaDoc("COUNTIF", "=COUNTIF(A1:A10, \">100\")", "Counts cells matching a single condition.", "Stats"),
        FormulaDoc("COUNTIFS", "=COUNTIFS(A1:A10, \"Sales\", B1:B10, \">50\")", "Counts cells matching multiple conditions.", "Stats"),
        FormulaDoc("SUMIF", "=SUMIF(A1:A10, \"Food\", B1:B10)", "Sums cells matching a single condition.", "Math"),
        FormulaDoc("SUMIFS", "=SUMIFS(C1:C10, A1:A10, \"Q4\", B1:B10, \">0\")", "Sums cells matching multiple conditions.", "Math"),
        FormulaDoc("IF", "=IF(A1>100, \"High\", \"Low\")", "Returns one value if true, another if false.", "Logic"),
        FormulaDoc("IFS", "=IFS(A1>90, \"A\", A1>80, \"B\", TRUE, \"C\")", "Checks multiple conditions in order.", "Logic"),
        FormulaDoc("AND", "=AND(A1>0, B1<100)", "Returns TRUE if all arguments are true.", "Logic"),
        FormulaDoc("OR", "=OR(A1=\"Yes\", B1=\"Yes\")", "Returns TRUE if any argument is true.", "Logic"),
        FormulaDoc("NOT", "=NOT(A1=0)", "Reverses the boolean logic of its argument.", "Logic"),
        FormulaDoc("IFERROR", "=IFERROR(A1/B1, 0)", "Returns fallback value if formula evaluates to an error.", "Logic"),
        FormulaDoc("VLOOKUP", "=VLOOKUP(E2, A2:C10, 3, FALSE)", "Looks up a value vertically in the first column.", "Lookup"),
        FormulaDoc("HLOOKUP", "=HLOOKUP(E2, A1:F4, 2, FALSE)", "Looks up a value horizontally in the first row.", "Lookup"),
        FormulaDoc("XLOOKUP", "=XLOOKUP(E2, A2:A10, C2:C10, \"Not Found\")", "Modern flexible lookup across any columns/rows.", "Lookup"),
        FormulaDoc("INDEX", "=INDEX(A1:C10, 2, 3)", "Returns value at row and column within a range.", "Lookup"),
        FormulaDoc("MATCH", "=MATCH(\"Target\", A1:A10, 0)", "Finds relative position of an item in a range.", "Lookup"),
        FormulaDoc("CONCAT", "=CONCAT(A1, \" \", B1)", "Joins multiple text strings together.", "Text"),
        FormulaDoc("LEFT", "=LEFT(A1, 4)", "Extracts characters from the start of text.", "Text"),
        FormulaDoc("RIGHT", "=RIGHT(A1, 4)", "Extracts characters from the end of text.", "Text"),
        FormulaDoc("MID", "=MID(A1, 2, 5)", "Extracts characters from the middle of text.", "Text"),
        FormulaDoc("LEN", "=LEN(A1)", "Returns character count of text.", "Text"),
        FormulaDoc("TRIM", "=TRIM(A1)", "Removes extra leading/trailing/double spaces.", "Text"),
        FormulaDoc("UPPER", "=UPPER(A1)", "Converts text to uppercase.", "Text"),
        FormulaDoc("LOWER", "=LOWER(A1)", "Converts text to lowercase.", "Text"),
        FormulaDoc("TODAY", "=TODAY()", "Returns today's date.", "Date"),
        FormulaDoc("NOW", "=NOW()", "Returns current date and time.", "Date"),
        FormulaDoc("DATE", "=DATE(2026, 12, 4)", "Constructs a date from year, month, day.", "Date"),
        FormulaDoc("DAY", "=DAY(A1)", "Extracts day of month (1-31).", "Date"),
        FormulaDoc("MONTH", "=MONTH(A1)", "Extracts month number (1-12).", "Date"),
        FormulaDoc("YEAR", "=YEAR(A1)", "Extracts 4-digit year.", "Date"),
        FormulaDoc("ROUND", "=ROUND(A1, 2)", "Rounds a number to specified decimal places.", "Math"),
        FormulaDoc("ABS", "=ABS(A1)", "Returns absolute value.", "Math"),
        FormulaDoc("PRODUCT", "=PRODUCT(A1:A5)", "Multiplies all numbers in a range.", "Math"),
        FormulaDoc("PMT", "=PMT(0.06/12, 60, -25000)", "Calculates periodic loan payment.", "Finance"),
        FormulaDoc("FV", "=FV(0.08/12, 120, -500)", "Calculates future value of an investment.", "Finance"),
        FormulaDoc("PV", "=PV(0.05, 10, -1000)", "Calculates present value of future cashflows.", "Finance"),
        FormulaDoc("NPV", "=NPV(0.10, B2:B6)", "Calculates net present value using a discount rate.", "Finance"),
        FormulaDoc("IRR", "=IRR(B1:B6)", "Calculates internal rate of return for cash flows.", "Finance")
    )

    fun suggest(prefix: String): List<FormulaDoc> {
        val clean = prefix.trim().removePrefix("=").substringAfterLast("(").substringAfterLast(",")
            .substringAfterLast("+").substringAfterLast("-").substringAfterLast("*").trim()
        if (clean.isEmpty()) return allFormulas.take(8)
        return allFormulas.filter { it.name.startsWith(clean, ignoreCase = true) }.take(6)
    }
}
