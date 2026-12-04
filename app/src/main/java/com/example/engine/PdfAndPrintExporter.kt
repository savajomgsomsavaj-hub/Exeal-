package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.model.CellAddress
import com.example.model.SheetData
import com.example.model.Workbook
import java.io.FileOutputStream
import java.io.OutputStream

object PdfAndPrintExporter {

    private const val PAGE_WIDTH = 595   // A4 portrait points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f

    fun exportPdf(workbook: Workbook, outputStream: OutputStream) {
        val doc = buildPdfDocument(workbook)
        try {
            doc.writeTo(outputStream)
        } finally {
            doc.close()
        }
    }

    fun printWorkbook(context: Context, workbook: Workbook) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "GRIDMIND - ${workbook.name}"
        printManager.print(jobName, GridmindPrintAdapter(workbook), null)
    }

    private fun buildPdfDocument(workbook: Workbook): PdfDocument {
        val doc = PdfDocument()
        val sheet = workbook.activeSheet
        drawSheetPages(doc, workbook.name, sheet)
        return doc
    }

    private fun drawSheetPages(doc: PdfDocument, workbookName: String, sheet: SheetData) {
        val populated = sheet.cells.keys.mapNotNull { CellAddress.fromKey(it) }
        val maxRow = (populated.maxOfOrNull { it.row } ?: 8).coerceAtLeast(1)
        val maxCol = (populated.maxOfOrNull { it.col } ?: 4).coerceAtLeast(1)

        val visibleCols = (0..maxCol).filter { it !in sheet.hiddenCols }.take(8)
        val colCount = visibleCols.size.coerceAtLeast(1)
        val usableWidth = PAGE_WIDTH - MARGIN * 2
        val colWidth = usableWidth / colCount
        val rowHeight = 22f

        val headerBgPaint = Paint().apply { color = Color.parseColor("#217346"); style = Paint.Style.FILL }
        val rowAltPaint = Paint().apply { color = Color.parseColor("#F4F7F5"); style = Paint.Style.FILL }
        val borderPaint = Paint().apply { color = Color.parseColor("#CBD5D0"); strokeWidth = 0.8f; style = Paint.Style.STROKE }
        val titlePaint = Paint().apply {
            color = Color.parseColor("#185C37")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#4B5E52")
            textSize = 9.5f
            isAntiAlias = true
        }
        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val cellTextPaint = Paint().apply {
            color = Color.parseColor("#132018")
            textSize = 9f
            isAntiAlias = true
        }

        val visibleRows = (0..maxRow).filter { it !in sheet.hiddenRows }
        val rowsPerPage = ((PAGE_HEIGHT - MARGIN * 2 - 70f) / rowHeight).toInt().coerceAtLeast(10)
        val pageChunks = visibleRows.chunked(rowsPerPage).ifEmpty { listOf(listOf(0)) }

        pageChunks.forEachIndexed { pageIndex, rowsChunk ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            canvas.drawColor(Color.WHITE)
            canvas.drawText("GRIDMIND — $workbookName", MARGIN, MARGIN + 14f, titlePaint)
            canvas.drawText(
                "Sheet: ${sheet.name}  •  Page ${pageIndex + 1} of ${pageChunks.size}",
                MARGIN,
                MARGIN + 28f,
                subtitlePaint
            )

            var y = MARGIN + 44f
            // Column header strip
            canvas.drawRect(MARGIN, y, MARGIN + usableWidth, y + rowHeight, headerBgPaint)
            visibleCols.forEachIndexed { cIdx, actualCol ->
                val x = MARGIN + cIdx * colWidth
                canvas.drawText(
                    CellAddress.colToLetters(actualCol),
                    x + 6f,
                    y + 15f,
                    headerTextPaint
                )
                canvas.drawRect(x, y, x + colWidth, y + rowHeight, borderPaint)
            }
            y += rowHeight

            rowsChunk.forEachIndexed { rOrder, actualRow ->
                if (rOrder % 2 == 1) {
                    canvas.drawRect(MARGIN, y, MARGIN + usableWidth, y + rowHeight, rowAltPaint)
                }
                visibleCols.forEachIndexed { cIdx, actualCol ->
                    val x = MARGIN + cIdx * colWidth
                    val cell = sheet.cellAt(actualRow, actualCol)
                    val paint = if (cell.effectiveBold || actualRow == 0) {
                        Paint(cellTextPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
                    } else {
                        cellTextPaint
                    }
                    val maxChars = (colWidth / 5.4f).toInt().coerceAtLeast(4)
                    val display = cell.computedValue.let {
                        if (it.length > maxChars) it.take(maxChars - 1) + "…" else it
                    }
                    canvas.drawText(display, x + 5f, y + 14.5f, paint)
                    canvas.drawRect(x, y, x + colWidth, y + rowHeight, borderPaint)
                }
                y += rowHeight
            }

            doc.finishPage(page)
        }
    }

    private class GridmindPrintAdapter(private val workbook: Workbook) : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("${workbook.name}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val pdfDoc = buildPdfDocument(workbook)
            try {
                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdfDoc.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.localizedMessage)
            } finally {
                pdfDoc.close()
            }
        }
    }
}
