package com.tubers.csvtool.data

object CsvWriter {
    fun escape(value: String, delimiter: Char): String {
        val needs = value.any { it == delimiter || it == '"' || it == '\n' || it == '\r' } ||
            value.startsWith(' ') || value.endsWith(' ')
        return if (needs) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    fun write(table: CsvTable, delimiter: Char = ',', includeHeader: Boolean = true): String {
        val sb = StringBuilder()
        val all = if (includeHeader) listOf(table.headers) + table.rows else table.rows
        all.forEach { row ->
            row.joinTo(sb, delimiter.toString()) { escape(it, delimiter) }
            sb.append("\r\n")
        }
        return sb.toString()
    }
}
