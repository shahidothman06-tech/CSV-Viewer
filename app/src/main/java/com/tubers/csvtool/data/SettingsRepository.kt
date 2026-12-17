package com.tubers.csvtool.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class Density { COMFORTABLE, COMPACT }
enum class DelimiterChoice(val char: Char?) { AUTO(null), COMMA(','), SEMICOLON(';'), TAB('\t'), PIPE('|') }
enum class EncodingChoice(val charsetName: String?) {
    AUTO(null), UTF8("UTF-8"), UTF16("UTF-16"), WINDOWS_1256("windows-1256"), ISO_8859_1("ISO-8859-1")
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val density: Density = Density.COMFORTABLE,
    val showRowNumbers: Boolean = true,
    val delimiter: DelimiterChoice = DelimiterChoice.AUTO,
    val encoding: EncodingChoice = EncodingChoice.AUTO,
    val firstRowIsHeader: Boolean = true,
    val autoSave: Boolean = false,
    val defaultExport: ExportFormat = ExportFormat.EXCEL,
    val keepRecents: Boolean = true,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val density = stringPreferencesKey("density")
        val rowNumbers = booleanPreferencesKey("row_numbers")
        val delimiter = stringPreferencesKey("delimiter")
        val encoding = stringPreferencesKey("encoding")
        val header = booleanPreferencesKey("first_row_header")
        val autoSave = booleanPreferencesKey("auto_save")
        val export = stringPreferencesKey("default_export")
        val keepRecents = booleanPreferencesKey("keep_recents")
        val recents = stringPreferencesKey("recents")
    }

    private inline fun <reified E : Enum<E>> Preferences.enum(key: Preferences.Key<String>, def: E): E =
        this[key]?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: def

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            theme = p.enum(K.theme, d.theme),
            density = p.enum(K.density, d.density),
            showRowNumbers = p[K.rowNumbers] ?: d.showRowNumbers,
            delimiter = p.enum(K.delimiter, d.delimiter),
            encoding = p.enum(K.encoding, d.encoding),
            firstRowIsHeader = p[K.header] ?: d.firstRowIsHeader,
            autoSave = p[K.autoSave] ?: d.autoSave,
            defaultExport = p.enum(K.export, d.defaultExport),
            keepRecents = p[K.keepRecents] ?: d.keepRecents,
        )
    }

    val recents: Flow<List<RecentFile>> = context.dataStore.data.map { p ->
        RecentFile.decodeList(p[K.recents].orEmpty())
    }

    suspend fun update(transform: (AppSettings) -> AppSettings, current: AppSettings) {
        val s = transform(current)
        context.dataStore.edit { p ->
            p[K.theme] = s.theme.name
            p[K.density] = s.density.name
            p[K.rowNumbers] = s.showRowNumbers
            p[K.delimiter] = s.delimiter.name
            p[K.encoding] = s.encoding.name
            p[K.header] = s.firstRowIsHeader
            p[K.autoSave] = s.autoSave
            p[K.export] = s.defaultExport.name
            p[K.keepRecents] = s.keepRecents
            if (!s.keepRecents) p.remove(K.recents)
        }
    }

    suspend fun addRecent(file: RecentFile, keep: Boolean) {
        if (!keep) return
        context.dataStore.edit { p ->
            val list = RecentFile.decodeList(p[K.recents].orEmpty()).filterNot { it.uri == file.uri }
            p[K.recents] = RecentFile.encodeList((listOf(file) + list).take(MAX_RECENTS))
        }
    }

    suspend fun removeRecent(uri: String) {
        context.dataStore.edit { p ->
            p[K.recents] = RecentFile.encodeList(RecentFile.decodeList(p[K.recents].orEmpty()).filterNot { it.uri == uri })
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }

    companion object { const val MAX_RECENTS = 15 }
}

data class RecentFile(val uri: String, val name: String, val rows: Int, val columns: Int, val openedAt: Long) {
    companion object {
        private const val SEP = '\u001F'
        private const val REC = '\u001E'
        fun encodeList(list: List<RecentFile>): String =
            list.joinToString(REC.toString()) { listOf(it.uri, it.name, it.rows, it.columns, it.openedAt).joinToString(SEP.toString()) }

        fun decodeList(s: String): List<RecentFile> =
            if (s.isEmpty()) emptyList() else s.split(REC).mapNotNull { part ->
                val f = part.split(SEP)
                if (f.size != 5) null else RecentFile(f[0], f[1], f[2].toIntOrNull() ?: 0, f[3].toIntOrNull() ?: 0, f[4].toLongOrNull() ?: 0)
            }
    }
}
