package com.tubers.csvtool.data

/** An in-memory table. [rows] always have exactly [headers].size cells. */
data class CsvTable(
    val headers: List<String>,
    val rows: List<List<String>>,
) {
    val columnCount: Int get() = headers.size
    val rowCount: Int get() = rows.size

    companion object {
        fun empty(columns: Int = 3): CsvTable =
            CsvTable(
                headers = (0 until columns).map { defaultColumnName(it) },
                rows = listOf(List(columns) { "" }),
            )

        /** A, B, ... Z, AA, AB ... */
        fun defaultColumnName(index: Int): String {
            var n = index
            val sb = StringBuilder()
            do {
                sb.insert(0, ('A' + n % 26))
                n = n / 26 - 1
            } while (n >= 0)
            return "Column " + sb
        }

        /** Builds a table from raw records, padding short rows. */
        fun fromRecords(records: List<List<String>>, firstRowIsHeader: Boolean): CsvTable {
            if (records.isEmpty()) return CsvTable(emptyList(), emptyList())
            val width = records.maxOf { it.size }
            fun pad(r: List<String>) = if (r.size == width) r else r + List(width - r.size) { "" }
            return if (firstRowIsHeader) {
                val head = pad(records.first()).mapIndexed { i, h -> h.ifBlank { defaultColumnName(i) } }
                CsvTable(head, records.drop(1).map(::pad))
            } else {
                CsvTable((0 until width).map(::defaultColumnName), records.map(::pad))
            }
        }
    }
}
