package com.tubers.csvtool.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ExportersTest {
    private val t = CsvTable(listOf("a", "b<"), listOf(listOf("x\"y", "12.5"), listOf("line\nbreak", "&")))

    @Test fun json() {
        val j = Exporters.toJson(t)
        assertTrue(j.contains("\"x\\\"y\""))
        assertTrue(j.contains("\"line\\nbreak\""))
        assertTrue(j.trim().startsWith("[") && j.trim().endsWith("]"))
    }

    @Test fun htmlEscapes() {
        val h = Exporters.toHtml(t, "t")
        assertTrue(h.contains("<th>b&lt;</th>"))
        assertTrue(h.contains("<td>&amp;</td>"))
    }

    @Test fun columnLetters() {
        assertEquals("A", Exporters.columnLetter(0))
        assertEquals("Z", Exporters.columnLetter(25))
        assertEquals("AA", Exporters.columnLetter(26))
        assertEquals("BA", Exporters.columnLetter(52))
    }

    @Test fun xlsxHasRequiredParts() {
        val out = ByteArrayOutputStream()
        Exporters.writeXlsx(t, out)
        val names = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { z ->
            while (true) { val e = z.nextEntry ?: break; names[e.name] = z.readBytes().toString(Charsets.UTF_8) }
        }
        assertTrue(names.keys.containsAll(listOf("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/worksheets/sheet1.xml")))
        val sheet = names["xl/worksheets/sheet1.xml"]!!
        assertTrue(sheet.contains("<c r=\"B2\"><v>12.5</v></c>"))
        assertTrue(sheet.contains("b&lt;"))
    }

    @Test fun charsetDetection() {
        assertEquals(Charsets.UTF_8, FileRepository.detectCharset("héllo".toByteArray(Charsets.UTF_8)))
        val arabic1256 = byteArrayOf(0xC7.toByte(), 0xE1.toByte(), 0xC7.toByte(), 0xD3.toByte(), 0xE3.toByte())
        assertEquals("windows-1256", FileRepository.detectCharset(arabic1256).name().lowercase())
    }

    @Test fun recentFileEncoding() {
        val list = listOf(RecentFile("content://a/b", "x,y.csv", 3, 2, 99L), RecentFile("content://c", "z.tsv", 0, 0, 1L))
        assertEquals(list, RecentFile.decodeList(RecentFile.encodeList(list)))
    }
}
