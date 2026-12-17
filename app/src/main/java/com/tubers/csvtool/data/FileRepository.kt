package com.tubers.csvtool.data

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.Charset
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.ByteBuffer

class FileTooLargeException(val bytes: Long) : Exception()

class FileRepository(private val resolver: ContentResolver) {

    data class Loaded(val table: CsvTable, val name: String, val delimiter: Char, val charset: String)

    fun displayName(uri: Uri): String {
        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0)
            }
        } catch (e: Exception) {
            // Fall back to the path below.
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "file.csv"
    }

    /** Keeps read (and, if granted, write) access across restarts for files picked with the system picker. */
    fun persistPermission(uri: Uri) {
        val rw = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            resolver.takePersistableUriPermission(uri, rw)
        } catch (e: SecurityException) {
            try { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e2: SecurityException) { }
        }
    }

    fun canWrite(uri: Uri): Boolean =
        resolver.persistedUriPermissions.any { it.uri == uri && it.isWritePermission }

    suspend fun load(uri: Uri, settings: AppSettings): Loaded = withContext(Dispatchers.IO) {
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buf); if (n < 0) break
                total += n
                if (total > MAX_BYTES) throw FileTooLargeException(total)
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } ?: throw java.io.FileNotFoundException(uri.toString())
        val charset = settings.encoding.charsetName?.let { Charset.forName(it) } ?: detectCharset(bytes)
        val text = String(bytes, charset)
        withContext(Dispatchers.Default) {
            val name = displayName(uri)
            val delim = settings.delimiter.char
                ?: if (name.endsWith(".tsv", true) || name.endsWith(".tab", true)) '\t' else CsvParser.detectDelimiter(text)
            val records = CsvParser.parse(text, delim)
            Loaded(CsvTable.fromRecords(records, settings.firstRowIsHeader), name, delim, charset.name())
        }
    }

    suspend fun writeText(uri: Uri, text: String, charset: String = "UTF-8") = withContext(Dispatchers.IO) {
        resolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charset.forName(charset))) }
            ?: throw java.io.IOException("Cannot write $uri")
    }

    suspend fun export(uri: Uri, table: CsvTable, format: ExportFormat, title: String) = withContext(Dispatchers.IO) {
        resolver.openOutputStream(uri, "wt")?.use { out -> writeFormat(out, table, format, title) }
            ?: throw java.io.IOException("Cannot write $uri")
    }

    companion object {
        /** 50 MB: keeps parsing within a phone's memory budget. */
        const val MAX_BYTES = 50L * 1024 * 1024

        fun writeFormat(out: java.io.OutputStream, table: CsvTable, format: ExportFormat, title: String) {
            when (format) {
                ExportFormat.CSV -> out.write(("\uFEFF" + CsvWriter.write(table, ',')).toByteArray(Charsets.UTF_8))
                ExportFormat.TSV -> out.write(CsvWriter.write(table, '\t').toByteArray(Charsets.UTF_8))
                ExportFormat.JSON -> out.write(Exporters.toJson(table).toByteArray(Charsets.UTF_8))
                ExportFormat.HTML -> out.write(Exporters.toHtml(table, title).toByteArray(Charsets.UTF_8))
                ExportFormat.EXCEL -> Exporters.writeXlsx(table, out)
                ExportFormat.PDF -> PdfExporter.write(table, title, out)
            }
        }

        /** BOM first, then strict UTF-8, then Windows-1256 (Arabic) as a common fallback. */
        fun detectCharset(bytes: ByteArray): Charset {
            if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) return Charsets.UTF_8
            if (bytes.size >= 2 && ((bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) || (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()))) return Charsets.UTF_16
            return try {
                Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                Charsets.UTF_8
            } catch (e: CharacterCodingException) {
                runCatching { Charset.forName("windows-1256") }.getOrDefault(Charsets.ISO_8859_1)
            }
        }
    }
}
