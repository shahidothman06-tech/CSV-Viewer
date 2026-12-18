package com.tubers.csvtool.ui

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.tubers.csvtool.R
import com.tubers.csvtool.data.AppSettings
import com.tubers.csvtool.data.CsvTable
import com.tubers.csvtool.data.CsvWriter
import com.tubers.csvtool.data.ExportFormat
import com.tubers.csvtool.data.FileRepository
import com.tubers.csvtool.data.FileTooLargeException
import com.tubers.csvtool.data.RecentFile
import com.tubers.csvtool.data.SettingsRepository
import com.tubers.csvtool.data.TableOps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class Screen { HOME, VIEWER, STATS, SETTINGS }

data class Document(
    val uri: Uri?,
    val name: String,
    val table: CsvTable,
    val delimiter: Char = ',',
    val charset: String = "UTF-8",
    val dirty: Boolean = false,
)

data class ViewOptions(
    val query: String = "",
    val sortCol: Int? = null,
    val ascending: Boolean = true,
    val filterCol: Int? = null,
    val filterValue: String? = null,
)

data class UiMessage(@StringRes val res: Int, val args: List<Any> = emptyList(), val id: Long = System.nanoTime())

class CsvViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val files = FileRepository(app.contentResolver)
    val settingsRepo = SettingsRepository(app)

    val settings: StateFlow<AppSettings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val recents: StateFlow<List<RecentFile>> =
        settingsRepo.recents.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _screen = MutableStateFlow(Screen.HOME)
    val screen = _screen.asStateFlow()

    private val _doc = MutableStateFlow<Document?>(null)
    val doc = _doc.asStateFlow()

    private val _options = MutableStateFlow(ViewOptions())
    val options = _options.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message = _message.asStateFlow()

    private val history = ArrayDeque<CsvTable>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo = _canUndo.asStateFlow()

    /** Row indices after search, filter and sort; computed off the main thread. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val visibleRows: StateFlow<List<Int>> = combine(_doc, _options) { d, o -> d to o }
        .mapLatest { (d, o) ->
            if (d == null) emptyList() else TableOps.visibleRows(d.table, o.query, o.filterCol, o.filterValue, o.sortCol, o.ascending)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var autoSaveJob: Job? = null

    init {
        // Restore the open file after process death (unsaved edits are not kept).
        saved.get<String>(KEY_URI)?.let { open(Uri.parse(it), fromRestore = true) }
    }

    fun consumeMessage() { _message.value = null }
    private fun say(@StringRes res: Int, vararg args: Any) { _message.value = UiMessage(res, args.toList()) }

    fun go(screen: Screen) { _screen.value = screen }

    /** Back navigation: returns false when the app should close. */
    fun back(): Boolean = when (_screen.value) {
        Screen.HOME -> false
        Screen.VIEWER -> { _screen.value = Screen.HOME; true }
        Screen.STATS -> { _screen.value = if (_doc.value != null) Screen.VIEWER else Screen.HOME; true }
        Screen.SETTINGS -> { _screen.value = Screen.HOME; true }
    }

    fun open(uri: Uri, fromRestore: Boolean = false, persist: Boolean = false) {
        viewModelScope.launch {
            _busy.value = true
            try {
                if (persist) files.persistPermission(uri)
                val loaded = files.load(uri, settings.value)
                setDocument(Document(uri, loaded.name, loaded.table, loaded.delimiter, loaded.charset))
                saved[KEY_URI] = uri.toString()
                settingsRepo.addRecent(
                    RecentFile(uri.toString(), loaded.name, loaded.table.rowCount, loaded.table.columnCount, System.currentTimeMillis()),
                    settings.value.keepRecents,
                )
                _screen.value = Screen.VIEWER
            } catch (e: FileTooLargeException) {
                say(R.string.msg_file_too_large)
            } catch (e: SecurityException) {
                settingsRepo.removeRecent(uri.toString())
                if (!fromRestore) say(R.string.msg_no_access)
            } catch (e: Exception) {
                if (!fromRestore) say(R.string.msg_open_failed)
            } finally {
                _busy.value = false
            }
        }
    }

    fun newFile() {
        setDocument(Document(null, getApplication<Application>().getString(R.string.untitled_file), CsvTable.empty()))
        saved.remove<String>(KEY_URI)
        _screen.value = Screen.VIEWER
        say(R.string.msg_new_file)
    }

    private fun setDocument(d: Document) {
        history.clear(); _canUndo.value = false
        _options.value = ViewOptions()
        _doc.value = d
    }

    private fun edit(transform: (CsvTable) -> CsvTable) {
        val d = _doc.value ?: return
        history.addLast(d.table)
        while (history.size > MAX_UNDO) history.removeFirst()
        _canUndo.value = true
        _doc.value = d.copy(table = transform(d.table), dirty = true)
        scheduleAutoSave()
    }

    fun undo() {
        val d = _doc.value ?: return
        val prev = history.removeLastOrNull() ?: return
        _canUndo.value = history.isNotEmpty()
        _doc.value = d.copy(table = prev, dirty = true)
        say(R.string.msg_undone)
        scheduleAutoSave()
    }

    fun setQuery(q: String) = _options.update { it.copy(query = q) }
    fun toggleSort(col: Int) = _options.update {
        if (it.sortCol == col) { if (it.ascending) it.copy(ascending = false) else it.copy(sortCol = null, ascending = true) }
        else it.copy(sortCol = col, ascending = true)
    }
    fun setFilter(col: Int?, value: String?) = _options.update { it.copy(filterCol = col, filterValue = value) }

    fun setCell(row: Int, col: Int, value: String) {
        if (_doc.value?.table?.rows?.getOrNull(row)?.getOrNull(col) == value) return
        edit { TableOps.setCell(it, row, col, value) }
    }
    fun renameColumn(col: Int, name: String) = edit { TableOps.renameColumn(it, col, name) }
    fun deleteColumn(col: Int) {
        edit { TableOps.deleteColumn(it, col) }
        _options.update { ViewOptions(query = it.query) }
        say(R.string.msg_column_deleted)
    }
    fun addRow(): Int {
        val n = _doc.value?.table?.rowCount ?: 0
        _options.update { it.copy(query = "", filterCol = null, filterValue = null, sortCol = null) }
        edit { TableOps.addRow(it) }
        return n
    }
    fun duplicateRow(row: Int) { edit { TableOps.duplicateRow(it, row) }; say(R.string.msg_row_duplicated) }
    fun deleteRow(row: Int) { edit { TableOps.deleteRow(it, row) }; say(R.string.msg_row_deleted, row + 1) }
    fun addColumn(name: String) {
        val t = _doc.value?.table ?: return
        val n = name.trim().ifEmpty { CsvTable.defaultColumnName(t.columnCount) }
        edit { TableOps.addColumn(it, n) }
        say(R.string.msg_column_added, n)
    }

    fun removeDuplicates() {
        val t = _doc.value?.table ?: return
        val (out, n) = TableOps.removeDuplicates(t)
        if (n == 0) say(R.string.msg_no_duplicates) else { edit { out }; say(R.string.msg_duplicates_removed, n) }
    }

    fun countMatches(find: String, ignoreCase: Boolean): Int =
        _doc.value?.table?.let { TableOps.countMatches(it, find, ignoreCase) } ?: 0

    fun replaceAll(find: String, replace: String, ignoreCase: Boolean) {
        val t = _doc.value?.table ?: return
        val (out, n) = TableOps.replaceAll(t, find, replace, ignoreCase)
        if (n == 0) say(R.string.msg_nothing_replaced) else { edit { out }; say(R.string.msg_replaced, n) }
    }

    // ---- Saving and export ----

    fun canSaveInPlace(): Boolean = _doc.value?.uri?.let { files.canWrite(it) } == true

    fun save() {
        val d = _doc.value ?: return
        val uri = d.uri ?: return
        viewModelScope.launch {
            try {
                files.writeText(uri, CsvWriter.write(d.table, d.delimiter), d.charset)
                _doc.update { it?.copy(dirty = false) }
                say(R.string.msg_saved)
            } catch (e: Exception) {
                say(R.string.msg_save_failed)
            }
        }
    }

    private fun scheduleAutoSave() {
        if (!settings.value.autoSave || !canSaveInPlace()) return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(1500)
            val d = _doc.value ?: return@launch
            runCatching { files.writeText(d.uri!!, CsvWriter.write(d.table, d.delimiter), d.charset) }
                .onSuccess { _doc.update { it?.copy(dirty = false) } }
        }
    }

    /** When true and a search or filter hides rows, export and share write only the rows shown. */
    var exportShownRowsOnly: Boolean = true

    private fun tableForExport(d: Document): Pair<com.tubers.csvtool.data.CsvTable, Boolean> {
        val shown = visibleRows.value
        val partial = exportShownRowsOnly && shown.size < d.table.rowCount
        return if (partial) d.table.copy(rows = shown.map { d.table.rows[it] }) to true else d.table to false
    }

    fun suggestedName(format: ExportFormat): String {
        val base = _doc.value?.name?.substringBeforeLast('.')?.ifBlank { null } ?: "table"
        return "$base.${format.extension}"
    }

    /** Writes to a location the user picked with the system "create document" screen. */
    fun exportTo(uri: Uri, format: ExportFormat) {
        val d = _doc.value ?: return
        viewModelScope.launch {
            _busy.value = true
            try {
                val (table, partial) = tableForExport(d)
                files.export(uri, table, format, d.name)
                // A filtered export is a separate file; don't make it the open document.
                if (format == ExportFormat.CSV && d.uri == null && !partial) {
                    files.persistPermission(uri)
                    _doc.update { it?.copy(uri = uri, name = files.displayName(uri), dirty = false) }
                    saved[KEY_URI] = uri.toString()
                }
                say(R.string.msg_exported, files.displayName(uri))
            } catch (e: Exception) {
                say(R.string.msg_export_failed)
            } finally { _busy.value = false }
        }
    }

    /** Writes a temporary copy in the app cache and returns a content Uri to share. */
    suspend fun shareFile(format: ExportFormat): Uri? {
        val d = _doc.value ?: return null
        val app = getApplication<Application>()
        return runCatching {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                val dir = File(app.cacheDir, "exports").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
                val f = File(dir, suggestedName(format))
                val table = tableForExport(d).first
                f.outputStream().use { FileRepository.writeFormat(it, table, format, d.name) }
                FileProvider.getUriForFile(app, app.packageName + ".fileprovider", f)
            }
        }.onFailure { say(R.string.msg_export_failed) }.getOrNull()
    }

    // ---- Settings ----

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepo.update(transform, settings.value) }
    }

    fun clearAppData() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            app.contentResolver.persistedUriPermissions.forEach {
                val flags = (if (it.isReadPermission) android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or
                    (if (it.isWritePermission) android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
                try { app.contentResolver.releasePersistableUriPermission(it.uri, flags) } catch (e: SecurityException) { }
            }
            settingsRepo.clearAll()
            File(app.cacheDir, "exports").deleteRecursively()
            say(R.string.msg_data_cleared)
        }
    }

    fun forgetRecent(uri: String) { viewModelScope.launch { settingsRepo.removeRecent(uri) } }

    companion object {
        private const val KEY_URI = "open_uri"
        private const val MAX_UNDO = 30
    }
}
