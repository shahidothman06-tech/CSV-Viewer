package com.tubers.csvtool.data

/**
 * RFC 4180 style parser: quoted fields, escaped quotes (""), embedded
 * delimiters and line breaks, CRLF/LF/CR line endings, optional BOM.
 */
object CsvParser {

    val CANDIDATES = charArrayOf(',', ';', '\t', '|')

    fun parse(text: String, delimiter: Char? = null): List<List<String>> {
        val src = text.removePrefix("\uFEFF")
        val delim = delimiter ?: detectDelimiter(src)
        val records = ArrayList<List<String>>()
        var record = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var fieldStarted = false
        var i = 0
        val n = src.length
        while (i < n) {
            val c = src[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < n && src[i + 1] == '"') {
                        field.append('"'); i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> if (field.isEmpty() && !fieldStarted) inQuotes = true else field.append(c)
                    delim -> { record.add(field.toString()); field.setLength(0); fieldStarted = false; i++; continue }
                    '\r', '\n' -> {
                        record.add(field.toString()); field.setLength(0); fieldStarted = false
                        records.add(record); record = ArrayList()
                        if (c == '\r' && i + 1 < n && src[i + 1] == '\n') i++
                        i++; continue
                    }
                    else -> field.append(c)
                }
            }
            fieldStarted = true
            i++
        }
        if (fieldStarted || field.isNotEmpty() || record.isNotEmpty()) {
            record.add(field.toString())
            records.add(record)
        }
        // Drop fully empty trailing lines.
        while (records.isNotEmpty() && records.last().all { it.isEmpty() } && records.last().size <= 1) {
            records.removeAt(records.lastIndex)
        }
        return records
    }

    /** Picks the candidate that splits the first lines most consistently. */
    fun detectDelimiter(text: String): Char {
        val lines = text.lineSequence().filter { it.isNotBlank() }.take(20).toList()
        if (lines.isEmpty()) return ','
        var best = ','
        var bestScore = -1.0
        for (d in CANDIDATES) {
            val counts = lines.map { countOutsideQuotes(it, d) }
            val first = counts.first()
            if (first == 0) continue
            val consistent = counts.count { it == first }.toDouble() / counts.size
            val score = consistent * 1000 + first
            if (score > bestScore) { bestScore = score; best = d }
        }
        return best
    }

    private fun countOutsideQuotes(line: String, d: Char): Int {
        var q = false
        var c = 0
        for (ch in line) {
            if (ch == '"') q = !q else if (ch == d && !q) c++
        }
        return c
    }
}
