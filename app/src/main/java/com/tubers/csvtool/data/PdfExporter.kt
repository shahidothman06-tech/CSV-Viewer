package com.tubers.csvtool.data

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/** Renders the table onto A4 landscape pages. Wide tables are clipped per column width. */
object PdfExporter {
    private const val PAGE_W = 842
    private const val PAGE_H = 595
    private const val MARGIN = 28f
    private const val ROW_H = 16f

    fun write(t: CsvTable, title: String, out: OutputStream) {
        val doc = PdfDocument()
        val text = Paint().apply { textSize = 8.5f; isAntiAlias = true }
        val bold = Paint(text).apply { typeface = Typeface.DEFAULT_BOLD }
        val line = Paint().apply { strokeWidth = 0.5f; color = 0xFFBBBBBB.toInt() }
        val usable = PAGE_W - 2 * MARGIN
        val colW = if (t.columnCount == 0) usable else (usable / t.columnCount).coerceAtLeast(40f)
        val visibleCols = if (t.columnCount == 0) 0 else minOf(t.columnCount, (usable / colW).toInt())
        val rowsPerPage = ((PAGE_H - 2 * MARGIN - 2 * ROW_H) / ROW_H).toInt()
        val pages = maxOf(1, (t.rowCount + rowsPerPage - 1) / rowsPerPage)

        fun fit(s: String, p: Paint): String {
            if (p.measureText(s) <= colW - 6) return s
            var end = s.length
            while (end > 0 && p.measureText(s, 0, end) + p.measureText("…") > colW - 6) end--
            return s.substring(0, end) + "…"
        }

        for (pi in 0 until pages) {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pi + 1).create())
            val cv = page.canvas
            cv.drawText("$title  (${pi + 1}/$pages)", MARGIN, MARGIN, bold)
            var y = MARGIN + ROW_H * 1.5f
            for (c in 0 until visibleCols) cv.drawText(fit(t.headers[c], bold), MARGIN + c * colW + 3, y, bold)
            cv.drawLine(MARGIN, y + 4, PAGE_W - MARGIN, y + 4, line)
            val from = pi * rowsPerPage
            for (r in from until minOf(t.rowCount, from + rowsPerPage)) {
                y += ROW_H
                for (c in 0 until visibleCols) cv.drawText(fit(t.rows[r][c], text), MARGIN + c * colW + 3, y, text)
                cv.drawLine(MARGIN, y + 4, PAGE_W - MARGIN, y + 4, line)
            }
            doc.finishPage(page)
        }
        doc.writeTo(out)
        doc.close()
    }
}
