package com.tubers.csvtool.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TableOpsTest {
    private val t = CsvTable(
        listOf("Name", "City", "Amount"),
        listOf(
            listOf("Aisha", "London", "1250"),
            listOf("Omar", "Paris", "980"),
            listOf("Aisha", "London", "1250"),
            listOf("Liu", "Tokyo", "2,310"),
        ),
    )

    @Test fun removeDuplicates() {
        val (out, n) = TableOps.removeDuplicates(t)
        assertEquals(1, n); assertEquals(3, out.rowCount)
    }

    @Test fun replaceAllCountsCells() {
        val (out, n) = TableOps.replaceAll(t, "london", "Londres", ignoreCase = true)
        assertEquals(2, n); assertEquals("Londres", out.rows[0][1])
        assertEquals(0, TableOps.replaceAll(t, "london", "x", ignoreCase = false).second)
    }

    @Test fun numericSortHandlesThousandsSeparators() {
        assertTrue(TableOps.isNumericColumn(t, 2))
        assertFalse(TableOps.isNumericColumn(t, 0))
        assertEquals(listOf(1, 0, 2, 3), TableOps.visibleRows(t, "", null, null, 2, true))
        assertEquals(listOf(3, 0, 2, 1), TableOps.visibleRows(t, "", null, null, 2, false))
    }

    @Test fun searchAndFilter() {
        assertEquals(listOf(1), TableOps.visibleRows(t, "par", null, null, null, true))
        assertEquals(listOf(0, 2), TableOps.visibleRows(t, "", 1, "London", null, true))
    }

    @Test fun editOps() {
        assertEquals("X", TableOps.setCell(t, 1, 0, "X").rows[1][0])
        assertEquals(5, TableOps.addRow(t).rowCount)
        assertEquals(t.rows[0], TableOps.duplicateRow(t, 0).rows[1])
        assertEquals(3, TableOps.deleteRow(t, 0).rowCount)
        val added = TableOps.addColumn(t, "Status")
        assertEquals(4, added.columnCount); assertTrue(added.rows.all { it.size == 4 })
        assertEquals(listOf("Name", "Amount"), TableOps.deleteColumn(t, 1).headers)
    }

    @Test fun stats() {
        val s = TableOps.stats(t)
        assertEquals(5790.0, s[2].sum!!, 0.001)
        assertEquals(980.0, s[2].min!!, 0.001)
        assertEquals("London", s[1].mostCommon)
        assertEquals(3, s[0].unique)
    }
}
