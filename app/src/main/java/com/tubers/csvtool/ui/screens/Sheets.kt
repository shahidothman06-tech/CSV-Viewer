package com.tubers.csvtool.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.LaunchedEffect
import com.tubers.csvtool.R
import com.tubers.csvtool.data.CsvTable
import com.tubers.csvtool.data.ExportFormat
import com.tubers.csvtool.ui.CsvViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
    }
}

@Composable
private fun SheetTitle(text: String) = Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

@Composable
fun EditCellSheet(
    column: String, rowNumber: Int, initial: String,
    onDismiss: () -> Unit, onSave: (String) -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit,
) {
    var value by rememberSaveable { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    Sheet(onDismiss) {
        SheetTitle(stringResource(R.string.edit_cell))
        OutlinedTextField(value, { value = it }, Modifier.fillMaxWidth().focusRequester(focus),
            label = { Text(stringResource(R.string.edit_cell_label, column, rowNumber)) }, maxLines = 5)
        LaunchedEffect(Unit) { try { focus.requestFocus() } catch (e: IllegalStateException) { } }
        Button(onClick = { onSave(value) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.save)) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onDuplicate, Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.duplicate_row)) }
            OutlinedButton(onClick = onDelete, Modifier.weight(1f).heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.delete_row)) }
        }
    }
}

@Composable
fun ColumnSheet(name: String, canDelete: Boolean, onDismiss: () -> Unit, onRename: (String) -> Unit, onDelete: () -> Unit) {
    var value by rememberSaveable { mutableStateOf(name) }
    Sheet(onDismiss) {
        SheetTitle(stringResource(R.string.column_options))
        OutlinedTextField(value, { value = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.column_name)) }, singleLine = true)
        Button(onClick = { onRename(value.trim().ifEmpty { name }) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.rename)) }
        if (canDelete) {
            OutlinedButton(onClick = onDelete, Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.delete_column)) }
        }
    }
}

@Composable
fun AddColumnSheet(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf("") }
    Sheet(onDismiss) {
        SheetTitle(stringResource(R.string.add_column_title))
        OutlinedTextField(value, { value = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.column_name)) },
            placeholder = { Text(stringResource(R.string.column_name_hint)) }, singleLine = true)
        Button(onClick = { onAdd(value) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.add_column_title)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(table: CsvTable, current: Int?, currentValue: String?, onDismiss: () -> Unit, onPick: (Int?, String?) -> Unit) {
    var col by rememberSaveable { mutableStateOf(current) }
    Sheet(onDismiss) {
        SheetTitle(stringResource(R.string.filter))
        Text(stringResource(R.string.filter_choose_column), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            table.headers.forEachIndexed { i, h -> FilterChip(selected = col == i, onClick = { col = i }, label = { Text(h, maxLines = 1) }) }
        }
        col?.let { c ->
            val values = remember(table, c) { table.rows.map { it[c] }.distinct().sorted() }
            if (values.size > MAX_FILTER_VALUES) {
                Text(stringResource(R.string.filter_too_many), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.filter_by, table.headers[c]), style = MaterialTheme.typography.titleSmall)
                FlowRow(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    values.forEach { v ->
                        FilterChip(selected = current == c && currentValue == v, onClick = { onPick(c, v) },
                            label = { Text(v.ifEmpty { "—" }, maxLines = 1) })
                    }
                }
            }
        }
        OutlinedButton(onClick = { onPick(null, null) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.clear_filter)) }
    }
}

private const val MAX_FILTER_VALUES = 60

fun ExportFormat.labelRes(): Int = when (this) {
    ExportFormat.CSV -> R.string.format_csv
    ExportFormat.TSV -> R.string.format_tsv
    ExportFormat.EXCEL -> R.string.format_excel
    ExportFormat.JSON -> R.string.format_json
    ExportFormat.PDF -> R.string.format_pdf
    ExportFormat.HTML -> R.string.format_html
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportSheet(name: String, rows: Int, shownRows: Int, columns: Int, initial: ExportFormat,
                shownOnlyInitial: Boolean, onShownOnlyChange: (Boolean) -> Unit, onDismiss: () -> Unit,
                onSave: (ExportFormat) -> Unit, onShare: (ExportFormat) -> Unit) {
    var fmt by rememberSaveable { mutableStateOf(initial) }
    var shownOnly by rememberSaveable { mutableStateOf(shownOnlyInitial) }
    val filtered = shownRows < rows
    Sheet(onDismiss) {
        SheetTitle(stringResource(R.string.export_title, name))
        if (filtered) {
            // A search or filter is on: let the person choose which rows to export, every time.
            listOf(true, false).forEach { option ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(selected = shownOnly == option, role = Role.RadioButton,
                        onClick = { shownOnly = option; onShownOnlyChange(option) }),
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = shownOnly == option, onClick = null)
                    Text(if (option) stringResource(R.string.export_shown_rows, shownRows, rows)
                         else stringResource(R.string.export_all_rows, rows), Modifier.padding(start = 8.dp))
                }
            }
        }
        val count = if (filtered && shownOnly) shownRows else rows
        Text(stringResource(R.string.export_note, count, columns), color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExportFormat.entries.forEach { f ->
                FilterChip(selected = fmt == f, onClick = { fmt = f }, label = { Text(stringResource(f.labelRes())) },
                    modifier = Modifier.heightIn(min = 48.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onSave(fmt) }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.save_to_device)) }
            OutlinedButton(onClick = { onShare(fmt) }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.share)) }
        }
    }
}

@Composable
fun FindReplaceSheet(vm: CsvViewModel, onDismiss: () -> Unit) {
    var find by rememberSaveable { mutableStateOf("") }
    var repl by rememberSaveable { mutableStateOf("") }
    var matchCase by rememberSaveable { mutableStateOf(false) }
    val count = remember(find, matchCase) { vm.countMatches(find, !matchCase) }
    Sheet(onDismiss) {
        SheetTitle(stringResource(R.string.tool_find))
        OutlinedTextField(find, { find = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.find)) }, singleLine = true)
        OutlinedTextField(repl, { repl = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.replace_with)) }, singleLine = true)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = matchCase, onValueChange = { matchCase = it }, role = Role.Checkbox),
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = matchCase, onCheckedChange = null)
            Text(stringResource(R.string.match_case), Modifier.padding(start = 8.dp))
        }
        if (find.isNotEmpty()) Text(stringResource(R.string.matches_count, count), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { vm.replaceAll(find, repl, !matchCase); onDismiss() }, enabled = find.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.replace_all)) }
    }
}
