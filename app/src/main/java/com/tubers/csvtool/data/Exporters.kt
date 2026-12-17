package com.tubers.csvtool.data

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportFormat(val extension: String, val mimeType: String) {
    CSV("csv", "text/csv"),
    TSV("tsv", "text/tab-separated-values"),
    EXCEL("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    JSON("json", "application/json"),
    PDF("pdf", "application/pdf"),
    HTML("html", "text/html"),
}

/** Exporters that need no Android APIs (PDF lives in PdfExporter). */
object Exporters {

    fun toJson(t: CsvTable): String {
        val sb = StringBuilder("[\n")
        t.rows.forEachIndexed { r, row ->
            sb.append("  {")
            t.headers.forEachIndexed { c, h ->
                if (c > 0) sb.append(", ")
                sb.append(jsonString(h)).append(": ").append(jsonString(row[c]))
            }
            sb.append("}")
            if (r < t.rows.lastIndex) sb.append(',')
            sb.append('\n')
        }
        return sb.append("]\n").toString()
    }

    fun jsonString(s: String): String {
        val sb = StringBuilder("\"")
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch < ' ') sb.append(String.format("\\u%04x", ch.code)) else sb.append(ch)
            }
        }
        return sb.append('"').toString()
    }

    fun xmlEscape(s: String): String = buildString(s.length) {
        for (ch in s) when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> if (ch < ' ' && ch != '\n' && ch != '\t' && ch != '\r') Unit else append(ch)
        }
    }

    fun toHtml(t: CsvTable, title: String): String = buildString {
        append("<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>")
        append(xmlEscape(title))
        append("</title><style>body{font-family:sans-serif}table{border-collapse:collapse}")
        append("th,td{border:1px solid #ccc;padding:4px 8px}th{background:#eee}</style></head><body>\n<table>\n<thead><tr>")
        t.headers.forEach { append("<th>").append(xmlEscape(it)).append("</th>") }
        append("</tr></thead>\n<tbody>\n")
        t.rows.forEach { row ->
            append("<tr>"); row.forEach { append("<td>").append(xmlEscape(it)).append("</td>") }; append("</tr>\n")
        }
        append("</tbody>\n</table>\n</body></html>\n")
    }

    /** Column letters for Excel: 0 -> A, 25 -> Z, 26 -> AA. */
    fun columnLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        do { sb.insert(0, 'A' + n % 26); n = n / 26 - 1 } while (n >= 0)
        return sb.toString()
    }

    /** Writes a minimal valid .xlsx (one sheet, inline strings, numbers as numbers). */
    fun writeXlsx(t: CsvTable, out: OutputStream, sheetName: String = "Sheet1") {
        ZipOutputStream(out).use { zip ->
            fun put(name: String, body: String) {
                zip.putNextEntry(ZipEntry(name)); zip.write(body.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            }
            put("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
            put("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            put("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="${xmlEscape(sheetName.take(31))}" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            put("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""")
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            val w = zip.bufferedWriter(Charsets.UTF_8)
            w.write("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            w.write("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            (listOf(t.headers) + t.rows).forEachIndexed { r, row ->
                w.write("<row r=\"${r + 1}\">")
                row.forEachIndexed { c, v ->
                    val ref = columnLetter(c) + (r + 1)
                    val num = if (r > 0) v.trim().toDoubleOrNull() else null
                    if (num != null && num.isFinite()) {
                        w.write("<c r=\"$ref\"><v>${v.trim()}</v></c>")
                    } else if (v.isNotEmpty()) {
                        w.write("<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${xmlEscape(v)}</t></is></c>")
                    }
                }
                w.write("</row>")
            }
            w.write("</sheetData></worksheet>")
            w.flush()
            zip.closeEntry()
        }
    }
}
