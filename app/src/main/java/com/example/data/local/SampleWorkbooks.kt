package com.example.data.local

import com.example.engine.FormulaEngine
import com.example.model.CellData
import com.example.model.CellFormat
import com.example.model.NumberFormatType
import com.example.model.SheetData
import com.example.model.Workbook
import java.util.UUID

object SampleWorkbooks {

    fun createStarterWorkbooks(ownerUid: String = "offline_local"): List<Workbook> {
        val now = System.currentTimeMillis()
        val suffix = ownerUid.take(8).replace(Regex("[^a-zA-Z0-9_-]"), "")
        val salesBook = createSalesAndProfitWorkbook(now, suffix)
        val budgetBook = createPersonalBudgetWorkbook(now - 60_000L, suffix)
        return listOf(
            FormulaEngine.recalculateWorkbook(salesBook),
            FormulaEngine.recalculateWorkbook(budgetBook)
        )
    }

    fun createBlankWorkbook(name: String = "Untitled Workbook", sector: String = "General"): Workbook {
        return Workbook(
            id = UUID.randomUUID().toString(),
            name = name,
            sheets = listOf(
                SheetData(
                    id = UUID.randomUUID().toString(),
                    name = "Sheet1",
                    rowCount = 35,
                    colCount = 12,
                    cells = emptyMap()
                )
            ),
            activeSheetIndex = 0,
            updatedAt = System.currentTimeMillis(),
            sector = sector
        )
    }

    private fun createSalesAndProfitWorkbook(timestamp: Long, suffix: String): Workbook {
        val salesCells = mapOf(
            "0,0" to boldCell("Product"),
            "0,1" to boldCell("Units"),
            "0,2" to boldCell("Price"),
            "0,3" to boldCell("Revenue"),
            "0,4" to boldCell("Cost"),
            "0,5" to boldCell("Profit"),
            "0,6" to boldCell("Tier"),

            "1,0" to plainCell("Cloud Suite"),
            "1,1" to plainCell("42"),
            "1,2" to currencyCell("240"),
            "1,3" to formulaCurrency("=B2*C2"),
            "1,4" to currencyCell("4200"),
            "1,5" to formulaCurrency("=D2-E2"),
            "1,6" to plainCell("=IF(F2>4000,\"Star\",\"Core\")"),

            "2,0" to plainCell("AI Add-On"),
            "2,1" to plainCell("68"),
            "2,2" to currencyCell("145"),
            "2,3" to formulaCurrency("=B3*C3"),
            "2,4" to currencyCell("3100"),
            "2,5" to formulaCurrency("=D3-E3"),
            "2,6" to plainCell("=IF(F3>4000,\"Star\",\"Core\")"),

            "3,0" to plainCell("Edge Sensor"),
            "3,1" to plainCell("31"),
            "3,2" to currencyCell("190"),
            "3,3" to formulaCurrency("=B4*C4"),
            "3,4" to currencyCell("3400"),
            "3,5" to formulaCurrency("=D4-E4"),
            "3,6" to plainCell("=IF(F4>4000,\"Star\",\"Core\")"),

            "4,0" to plainCell("Data Bridge"),
            "4,1" to plainCell("54"),
            "4,2" to currencyCell("120"),
            "4,3" to formulaCurrency("=B5*C5"),
            "4,4" to currencyCell("2900"),
            "4,5" to formulaCurrency("=D5-E5"),
            "4,6" to plainCell("=IF(F5>4000,\"Star\",\"Core\")"),

            "5,0" to plainCell("Support Pack"),
            "5,1" to plainCell("25"),
            "5,2" to currencyCell("160"),
            "5,3" to formulaCurrency("=B6*C6"),
            "5,4" to currencyCell("1100"),
            "5,5" to formulaCurrency("=D6-E6"),
            "5,6" to plainCell("=IF(F6>4000,\"Star\",\"Core\")"),

            "7,0" to boldCell("Total"),
            "7,1" to boldCell("=SUM(B2:B6)"),
            "7,3" to boldCurrency("=SUM(D2:D6)"),
            "7,4" to boldCurrency("=SUM(E2:E6)"),
            "7,5" to boldCurrency("=SUM(F2:F6)"),

            "8,0" to boldCell("Average"),
            "8,3" to formulaCurrency("=AVERAGE(D2:D6)"),
            "8,5" to formulaCurrency("=AVERAGE(F2:F6)"),

            "9,0" to boldCell("Max Profit"),
            "9,5" to formulaCurrency("=MAX(F2:F6)")
        )

        val expenseCells = mapOf(
            "0,0" to boldCell("Category"),
            "0,1" to boldCell("Budget"),
            "0,2" to boldCell("Actual"),
            "0,3" to boldCell("Variance"),
            "0,4" to boldCell("Status"),

            "1,0" to plainCell("Cloud Infra"),
            "1,1" to currencyCell("3500"),
            "1,2" to currencyCell("3280"),
            "1,3" to formulaCurrency("=B2-C2"),
            "1,4" to plainCell("=IF(D2>=0,\"Under\",\"Over\")"),

            "2,0" to plainCell("Marketing"),
            "2,1" to currencyCell("4200"),
            "2,2" to currencyCell("4650"),
            "2,3" to formulaCurrency("=B3-C3"),
            "2,4" to plainCell("=IF(D3>=0,\"Under\",\"Over\")"),

            "3,0" to plainCell("Operations"),
            "3,1" to currencyCell("2800"),
            "3,2" to currencyCell("2590"),
            "3,3" to formulaCurrency("=B4-C4"),
            "3,4" to plainCell("=IF(D4>=0,\"Under\",\"Over\")"),

            "4,0" to plainCell("R&D Tools"),
            "4,1" to currencyCell("1900"),
            "4,2" to currencyCell("1720"),
            "4,3" to formulaCurrency("=B5-C5"),
            "4,4" to plainCell("=IF(D5>=0,\"Under\",\"Over\")"),

            "6,0" to boldCell("Total"),
            "6,1" to boldCurrency("=SUM(B2:B5)"),
            "6,2" to boldCurrency("=SUM(C2:C5)"),
            "6,3" to boldCurrency("=SUM(D2:D5)")
        )

        return Workbook(
            id = "starter_q4_sales_$suffix",
            name = "Q4 Sales & Profit",
            sheets = listOf(
                SheetData(id = "sales_sheet", name = "Sales", rowCount = 35, colCount = 12, cells = salesCells, frozenRows = 1),
                SheetData(id = "expenses_sheet", name = "Expenses", rowCount = 35, colCount = 12, cells = expenseCells, frozenRows = 1)
            ),
            activeSheetIndex = 0,
            updatedAt = timestamp,
            sector = "Sales",
            isFavorite = true
        )
    }

    private fun createPersonalBudgetWorkbook(timestamp: Long, suffix: String): Workbook {
        val cells = mapOf(
            "0,0" to boldCell("Expense Item"),
            "0,1" to boldCell("Month 1"),
            "0,2" to boldCell("Month 2"),
            "0,3" to boldCell("Total"),

            "1,0" to plainCell("Housing"),
            "1,1" to currencyCell("1650"),
            "1,2" to currencyCell("1650"),
            "1,3" to formulaCurrency("=SUM(B2:C2)"),

            "2,0" to plainCell("Groceries"),
            "2,1" to currencyCell("540"),
            "2,2" to currencyCell("595"),
            "2,3" to formulaCurrency("=SUM(B3:C3)"),

            "3,0" to plainCell("Utilities"),
            "3,1" to currencyCell("210"),
            "3,2" to currencyCell("195"),
            "3,3" to formulaCurrency("=SUM(B4:C4)"),

            "4,0" to plainCell("Transport"),
            "4,1" to currencyCell("180"),
            "4,2" to currencyCell("225"),
            "4,3" to formulaCurrency("=SUM(B5:C5)"),

            "5,0" to plainCell("Subscriptions"),
            "5,1" to currencyCell("95"),
            "5,2" to currencyCell("95"),
            "5,3" to formulaCurrency("=SUM(B6:C6)"),

            "7,0" to boldCell("Total Spend"),
            "7,1" to boldCurrency("=SUM(B2:B6)"),
            "7,2" to boldCurrency("=SUM(C2:C6)"),
            "7,3" to boldCurrency("=SUM(D2:D6)"),

            "8,0" to boldCell("Lowest Item"),
            "8,3" to formulaCurrency("=MIN(D2:D6)")
        )

        return Workbook(
            id = "starter_personal_budget_$suffix",
            name = "Personal Budget",
            sheets = listOf(
                SheetData(id = "budget_sheet", name = "Monthly", rowCount = 35, colCount = 12, cells = cells, frozenRows = 1)
            ),
            activeSheetIndex = 0,
            updatedAt = timestamp,
            sector = "Personal Finance"
        )
    }

    private fun boldCell(value: String) = CellData(
        rawInput = value,
        isBold = true,
        format = CellFormat(bold = true, bgColorHex = "#E7F5EC", textColorHex = "#185C37")
    )

    private fun plainCell(value: String) = CellData(rawInput = value, isBold = false)

    private fun currencyCell(value: String) = CellData(
        rawInput = value,
        format = CellFormat(numberFormat = NumberFormatType.CURRENCY)
    )

    private fun formulaCurrency(value: String) = CellData(
        rawInput = value,
        format = CellFormat(numberFormat = NumberFormatType.CURRENCY)
    )

    private fun boldCurrency(value: String) = CellData(
        rawInput = value,
        isBold = true,
        format = CellFormat(bold = true, numberFormat = NumberFormatType.CURRENCY, bgColorHex = "#F0F4F1")
    )
}
