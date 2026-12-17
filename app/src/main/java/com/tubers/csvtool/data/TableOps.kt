package com.tubers.csvtool.data

import java.text.NumberFormat
import java.util.Locale

/** Pure table operations. Every function returns a new table. */
object TableOps {

    fun setCell(t: CsvTable, row: Int, col: Int, value: String): CsvTable =
        t.copy(rows = t.rows.mapIndexed { r, cells ->
            if (r == row) cells.mapIndexed { c, v -> if (c == col) value else v } else cells
        })

    fun addRow(t: CsvTable, at: Int = t.rowCount): CsvTable =
        t.copy(rows = t.rows.toMutableList().apply { add(at.coerceIn(0, size), List(t.columnCount) { "" }) })

    fun duplicateRow(t: CsvTable, row: Int): CsvTable =
        t.copy(rows = t.rows.toMutableList().apply { add(row + 1, t.rows[row]) })

    fun deleteRow(t: CsvTable, row: Int): CsvTable =
        t.copy(rows = t.rows.filterIndexed { i, _ -> i != row })

    fun addColumn(t: CsvTable, name: String): CsvTable =
        CsvTable(t.headers + name, t.rows.map { it + "" })

    fun renameColumn(t: CsvTable, col: Int, name: String): CsvTable =
        t.copy(headers = t.headers.mapIndexed { i, h -> if (i == col) name else h })

    fun deleteColumn(t: CsvTable, col: Int): CsvTable =
        CsvTable(t.headers.filterIndexed { i, _ -> i != col }, t.rows.map { r -> r.filterIndexed { i, _ -> i != col } })

    /** Returns the table without exact duplicate rows (first one kept) and how many were removed. */
    fun removeDuplicates(t: CsvTable): Pair<CsvTable, Int> {
        val seen = HashSet<List<String>>()
        val kept = t.rows.filter { seen.add(it) }
        return t.copy(rows = kept) to (t.rowCount - kept.size)
    }

    fun countMatches(t: CsvTable, find: String, ignoreCase: Boolean): Int {
        if (find.isEmpty()) return 0
        return t.rows.sumOf { r -> r.count { it.contains(find, ignoreCase) } }
    }

    fun replaceAll(t: CsvTable, find: String, replace: String, ignoreCase: Boolean): Pair<CsvTable, Int> {
        if (find.isEmpty()) return t to 0
        var n = 0
        val rows = t.rows.map { r ->
            r.map { v -> if (v.contains(find, ignoreCase)) { n++; v.replace(find, replace, ignoreCase) } else v }
        }
        return t.copy(rows = rows) to n
    }

    fun parseNumber(s: String): Double? {
        val v = s.trim()
        if (v.isEmpty()) return null
        return v.replace(",", "").toDoubleOrNull()
    }

    fun isNumericColumn(t: CsvTable, col: Int): Boolean {
        val vals = t.rows.map { it[col] }.filter { it.isNotBlank() }
        return vals.isNotEmpty() && vals.count { parseNumber(it) != null } >= vals.size * 0.9
    }

    /** Indices of rows to show, after search, filter and sort. */
    fun visibleRows(
        t: CsvTable,
        query: String,
        filterCol: Int?,
        filterValue: String?,
        sortCol: Int?,
        ascending: Boolean,
    ): List<Int> {
        val q = query.trim()
        var idx = t.rows.indices.filter { r ->
            val row = t.rows[r]
            (filterCol == null || filterValue == null || row.getOrNull(filterCol) == filterValue) &&
                (q.isEmpty() || row.any { it.contains(q, ignoreCase = true) })
        }
        if (sortCol != null && sortCol < t.columnCount) {
            val numeric = isNumericColumn(t, sortCol)
            val cmp: Comparator<Int> = if (numeric) {
                compareBy(nullsLast()) { r: Int -> parseNumber(t.rows[r][sortCol]) }
            } else {
                Comparator { a, b -> String.CASE_INSENSITIVE_ORDER.compare(t.rows[a][sortCol], t.rows[b][sortCol]) }
            }
            idx = idx.sortedWith(if (ascending) cmp else cmp.reversed())
        }
        return idx
    }

    data class ColumnStats(
        val name: String,
        val numeric: Boolean,
        val filled: Int,
        val total: Int,
        val unique: Int,
        val sum: Double? = null,
        val average: Double? = null,
        val min: Double? = null,
        val max: Double? = null,
        val mostCommon: String? = null,
    )

    fun stats(t: CsvTable): List<ColumnStats> = t.headers.indices.map { c ->
        val vals = t.rows.map { it[c] }.filter { it.isNotBlank() }
        val unique = vals.toSet().size
        if (isNumericColumn(t, c)) {
            val nums = vals.mapNotNull(::parseNumber)
            ColumnStats(
                name = t.headers[c], numeric = true, filled = vals.size, total = t.rowCount, unique = unique,
                sum = nums.sum(), average = if (nums.isEmpty()) null else nums.average(),
                min = nums.minOrNull(), max = nums.maxOrNull(),
            )
        } else {
            val top = vals.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            ColumnStats(t.headers[c], false, vals.size, t.rowCount, unique, mostCommon = top)
        }
    }

    fun formatNumber(d: Double, locale: Locale = Locale.getDefault()): String =
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }.format(d)
}
