package com.example

import com.example.data.local.SampleWorkbooks
import com.example.data.local.WorkbookSerializer
import com.example.data.templates.SectorTemplates
import com.example.engine.CsvCodec
import com.example.engine.FormulaCatalog
import com.example.engine.FormulaEngine
import com.example.engine.LocalChartGenerator
import com.example.engine.SheetOperations
import com.example.model.CellAddress
import com.example.model.CellData
import com.example.model.CellRange
import com.example.model.ChartType
import com.example.model.SheetData
import com.example.model.Workbook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class FormulaEngineTest {

    @Test
    fun testStarterWorkbookFormulas() {
        val books = SampleWorkbooks.createStarterWorkbooks()
        val salesSheet = books.first().sheets.first()

        // Row 1: Units 42 * Price 240 = 10080 (currency formatted)
        assertEquals(10080.0, salesSheet.cellAt(1, 3).numericValue ?: 0.0, 0.01)
        // Profit: 10080 - 4200 = 5880
        assertEquals(5880.0, salesSheet.cellAt(1, 5).numericValue ?: 0.0, 0.01)
        // IF(5880 > 4000, "Star", "Core") -> "Star"
        assertEquals("Star", salesSheet.cellAt(1, 6).computedValue)
        // Total units SUM(B2:B6) = 220
        assertEquals("220", salesSheet.cellAt(7, 1).computedValue)
    }

    @Test
    fun testAll43FormulaFunctionsAndCatalogCoverage() {
        assertEquals(43, FormulaCatalog.allFormulas.size)

        val sheet1 = SheetData(
            id = "s1",
            name = "Data",
            cells = mapOf(
                "0,0" to CellData("Apple"),
                "0,1" to CellData("10"),
                "1,0" to CellData("Banana"),
                "1,1" to CellData("20"),
                "2,0" to CellData("Apple"),
                "2,1" to CellData("30"),
                "3,0" to CellData("  Hi  "),
                "3,1" to CellData("-15"),

                "0,3" to CellData("=SUM(B1:B3)"),
                "1,3" to CellData("=AVERAGE(B1:B3)"),
                "2,3" to CellData("=MIN(B1:B3)"),
                "3,3" to CellData("=MAX(B1:B3)"),
                "4,3" to CellData("=COUNT(B1:B4)"),
                "5,3" to CellData("=COUNTA(A1:A4)"),
                "6,3" to CellData("=COUNTIF(A1:A3,\"Apple\")"),
                "7,3" to CellData("=COUNTIFS(A1:A3,\"Apple\",B1:B3,\">15\")"),
                "8,3" to CellData("=SUMIF(A1:A3,\"Apple\",B1:B3)"),
                "9,3" to CellData("=SUMIFS(B1:B3,A1:A3,\"Apple\",B1:B3,\">15\")"),
                "10,3" to CellData("=IF(D1>=60,\"Pass\",\"Fail\")"),
                "11,3" to CellData("=IFS(D1>100,\"A\",D1>=60,\"B\",TRUE,\"C\")"),
                "12,3" to CellData("=AND(B1=10,B2=20)"),
                "13,3" to CellData("=OR(B1=99,B2=20)"),
                "14,3" to CellData("=NOT(B1=99)"),
                "15,3" to CellData("=IFERROR(10/0,999)"),
                "16,3" to CellData("=VLOOKUP(\"Banana\",A1:B3,2,FALSE)"),
                "17,3" to CellData("=HLOOKUP(10,A1:B3,2,FALSE)"),
                "18,3" to CellData("=XLOOKUP(\"Banana\",A1:A3,B1:B3,\"Miss\")"),
                "19,3" to CellData("=INDEX(A1:B3,2,2)"),
                "20,3" to CellData("=MATCH(\"Banana\",A1:A3,0)"),
                "21,3" to CellData("=CONCAT(UPPER(LEFT(A1,3)),\"-\",LOWER(RIGHT(A2,2)))"),
                "22,3" to CellData("=MID(A2,2,3)"),
                "23,3" to CellData("=LEN(TRIM(A4))"),
                "24,3" to CellData("=YEAR(DATE(2026,12,4))"),
                "25,3" to CellData("=MONTH(DATE(2026,12,4))"),
                "26,3" to CellData("=DAY(DATE(2026,12,4))"),
                "27,3" to CellData("=ROUND(12.3456,2)"),
                "28,3" to CellData("=ABS(B4)"),
                "29,3" to CellData("=PRODUCT(B1:B3)"),
                "30,3" to CellData("=ROUND(PMT(0.06/12,12,-1200),2)"),
                "31,3" to CellData("=ROUND(FV(0.05,2,0,-1000),2)"),
                "32,3" to CellData("=ROUND(PV(0.05,2,0,-1102.5),2)"),
                "33,3" to CellData("=ROUND(NPV(0.10,B1:B3),2)"),
                "34,3" to CellData("=ROUND(IRR(B4:B4),2)"),
                "35,3" to CellData("=YEAR(TODAY())"),
                "36,3" to CellData("=YEAR(NOW())")
            )
        )
        val cashSheet = SheetData(
            id = "s2",
            name = "Cash",
            cells = mapOf(
                "0,0" to CellData("-100"),
                "1,0" to CellData("60"),
                "2,0" to CellData("60"),
                "3,0" to CellData("=ROUND(IRR(A1:A3)*100,1)")
            )
        )
        val book = FormulaEngine.recalculateWorkbook(
            Workbook(
                id = "w_all",
                name = "All44",
                sheets = listOf(sheet1, cashSheet),
                namedRanges = mapOf("SalesNums" to "B1:B3")
            )
        )
        val s = book.sheets[0]
        assertEquals("60", s.cellAt(0, 3).computedValue)
        assertEquals("20", s.cellAt(1, 3).computedValue)
        assertEquals("10", s.cellAt(2, 3).computedValue)
        assertEquals("30", s.cellAt(3, 3).computedValue)
        assertEquals("4", s.cellAt(4, 3).computedValue)
        assertEquals("4", s.cellAt(5, 3).computedValue)
        assertEquals("2", s.cellAt(6, 3).computedValue)
        assertEquals("1", s.cellAt(7, 3).computedValue)
        assertEquals("40", s.cellAt(8, 3).computedValue)
        assertEquals("30", s.cellAt(9, 3).computedValue)
        assertEquals("Pass", s.cellAt(10, 3).computedValue)
        assertEquals("B", s.cellAt(11, 3).computedValue)
        assertEquals("TRUE", s.cellAt(12, 3).computedValue)
        assertEquals("TRUE", s.cellAt(13, 3).computedValue)
        assertEquals("TRUE", s.cellAt(14, 3).computedValue)
        assertEquals("999", s.cellAt(15, 3).computedValue)
        assertEquals("20", s.cellAt(16, 3).computedValue)
        assertEquals("20", s.cellAt(17, 3).computedValue)
        assertEquals("20", s.cellAt(18, 3).computedValue)
        assertEquals("20", s.cellAt(19, 3).computedValue)
        assertEquals("2", s.cellAt(20, 3).computedValue)
        assertEquals("APP-na", s.cellAt(21, 3).computedValue)
        assertEquals("ana", s.cellAt(22, 3).computedValue)
        assertEquals("2", s.cellAt(23, 3).computedValue)
        assertEquals("2026", s.cellAt(24, 3).computedValue)
        assertEquals("12", s.cellAt(25, 3).computedValue)
        assertEquals("4", s.cellAt(26, 3).computedValue)
        assertEquals("12.35", s.cellAt(27, 3).computedValue)
        assertEquals("15", s.cellAt(28, 3).computedValue)
        assertEquals("6000", s.cellAt(29, 3).computedValue)
        assertEquals("103.28", s.cellAt(30, 3).computedValue)
        assertEquals("1102.5", s.cellAt(31, 3).computedValue)
        assertEquals("1000", s.cellAt(32, 3).computedValue)
        assertEquals("48.16", s.cellAt(33, 3).computedValue)
        assertTrue((book.sheets[1].cellAt(3, 0).numericValue ?: 0.0) > 10.0)
    }

    @Test
    fun testAll31SectorTemplatesCalculateCleanly() {
        assertEquals(31, SectorTemplates.allTemplates.size)
        for (tpl in SectorTemplates.allTemplates) {
            val wb = SectorTemplates.createWorkbookFromTemplate(tpl)
            val hasError = wb.sheets.any { s -> s.cells.values.any { it.isError } }
            assertTrue("Template ${tpl.sector} had formula errors", !hasError)
            val chart = LocalChartGenerator.generateFromSheet(wb.activeSheet, null, ChartType.BAR)
            assertNotNull("Template ${tpl.sector} should generate a chart", chart)
        }
    }

    @Test
    fun testSheetOperationsAndPivot() {
        val books = SampleWorkbooks.createStarterWorkbooks()
        val orig = books.first()

        val sorted = SheetOperations.sortRowsByColumn(orig.activeSheet, sortCol = 1, ascending = true)
        assertEquals("Support Pack", sorted.cellAt(1, 0).computedValue)

        val filtered = SheetOperations.filterRowsByColumn(orig.activeSheet, filterCol = 6, query = "Star")
        assertTrue(filtered.hiddenRows.isNotEmpty())

        val pivot = SheetOperations.computePivotTable(orig.activeSheet, groupCol = 6, valueCol = 5)
        assertTrue(pivot.isNotEmpty())
    }

    @Test
    fun testCsvRoundTrip() {
        val sheet = SheetData(
            id = "csv",
            name = "Export",
            cells = mapOf(
                "0,0" to CellData("Item", "Item"),
                "0,1" to CellData("Amount", "Amount"),
                "1,0" to CellData("Cloud, Pro", "Cloud, Pro"),
                "1,1" to CellData("1250", "1250")
            )
        )
        val out = ByteArrayOutputStream()
        CsvCodec.writeCsv(sheet, out)
        val parsed = CsvCodec.parseCsv(ByteArrayInputStream(out.toByteArray()), "Imported")
        assertEquals("Cloud, Pro", parsed.cellAt(1, 0).rawInput)
        assertEquals("1250", parsed.cellAt(1, 1).rawInput)
    }
}
