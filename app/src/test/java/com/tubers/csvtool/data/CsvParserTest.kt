package com.tubers.csvtool.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvParserTest {
    @Test fun simple() {
        assertEquals(listOf(listOf("a", "b"), listOf("1", "2")), CsvParser.parse("a,b\n1,2\n"))
    }

    @Test fun quotedFieldsWithDelimiterNewlineAndQuotes() {
        val r = CsvParser.parse("name,note\r\n\"Khan, Aisha\",\"said \"\"hi\"\"\nthen left\"\r\n")
        assertEquals(listOf("name", "note"), r[0])
        assertEquals(listOf("Khan, Aisha", "said \"hi\"\nthen left"), r[1])
        assertEquals(2, r.size)
    }

    @Test fun bomIsRemoved() {
        assertEquals("a", CsvParser.parse("\uFEFFa,b")[0][0])
    }

    @Test fun emptyTrailingFieldKept() {
        assertEquals(listOf("a", "b", ""), CsvParser.parse("a,b,\n")[0])
    }

    @Test fun noTrailingNewline() {
        assertEquals(listOf(listOf("x", "y")), CsvParser.parse("x,y"))
    }

    @Test fun detectsSemicolonTabAndPipe() {
        assertEquals(';', CsvParser.detectDelimiter("a;b;c\n1;2;3\n"))
        assertEquals('\t', CsvParser.detectDelimiter("a\tb\n1\t2\n"))
        assertEquals('|', CsvParser.detectDelimiter("a|b\n1|2\n"))
        assertEquals(',', CsvParser.detectDelimiter("\"a;x\",b\n\"1;y\",2\n"))
    }

    @Test fun arabicText() {
        assertEquals(listOf("الاسم", "المدينة"), CsvParser.parse("الاسم,المدينة\n")[0])
    }

    @Test fun fromRecordsPadsShortRowsAndNamesBlankHeaders() {
        val t = CsvTable.fromRecords(listOf(listOf("a", ""), listOf("1")), firstRowIsHeader = true)
        assertEquals(listOf("a", "Column B"), t.headers)
        assertEquals(listOf("1", ""), t.rows[0])
    }

    @Test fun writerRoundTrip() {
        val t = CsvTable(listOf("h1", "h2"), listOf(listOf("a,b", "x\"y"), listOf("line\nbreak", " pad ")))
        val parsed = CsvParser.parse(CsvWriter.write(t), ',')
        assertEquals(t, CsvTable.fromRecords(parsed, true))
    }

    @Test fun writerTsv() {
        assertEquals("a\tb\r\n", CsvWriter.write(CsvTable(listOf("a", "b"), emptyList()), '\t'))
    }
}
