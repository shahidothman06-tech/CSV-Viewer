package com.tubers.csvtool.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tubers.csvtool.R
import com.tubers.csvtool.data.CsvTable
import com.tubers.csvtool.data.Density
import com.tubers.csvtool.data.TableOps
import com.tubers.csvtool.ui.CsvViewModel
import com.tubers.csvtool.ui.Screen
import com.tubers.csvtool.ui.components.AppIcon
import com.tubers.csvtool.ui.components.BackTopBar
import com.tubers.csvtool.ui.components.ToolbarButton

@Composable
fun ViewerScreen(vm: CsvViewModel, onExport: () -> Unit, onSaveAs: () -> Unit, onFind: () -> Unit) {
    val doc by vm.doc.collectAsStateWithLifecycle()
    val options by vm.options.collectAsStateWithLifecycle()
    val visible by vm.visibleRows.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val d = doc ?: return
    val t = d.table

    var editCell by rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }
    var columnSheet by rememberSaveable { mutableStateOf<Int?>(null) }
    var showAddColumn by rememberSaveable { mutableStateOf(false) }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }

    val summary = if (visible.size == t.rowCount) stringResource(R.string.summary_all, t.rowCount, t.columnCount)
    else stringResource(R.string.summary_filtered, visible.size, t.rowCount, t.columnCount)
    val subtitle = if (d.dirty) summary + " · " + stringResource(R.string.unsaved) else summary

    Column(Modifier.fillMaxSize()) {
        BackTopBar(title = d.name, subtitle = subtitle, onBack = { vm.back() }) {
            ToolbarButton(R.drawable.ic_undo, stringResource(R.string.undo), enabled = canUndo) { vm.undo() }
            ToolbarButton(R.drawable.ic_export, stringResource(R.string.export), onClick = onExport)
            Box {
                ToolbarButton(R.drawable.ic_more, stringResource(R.string.more_options)) { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (vm.canSaveInPlace()) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.save)) }, leadingIcon = { AppIcon(R.drawable.ic_save, null) },
                            onClick = { menu = false; vm.save() })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.save_as)) }, leadingIcon = { AppIcon(R.drawable.ic_save, null) },
                        onClick = { menu = false; onSaveAs() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.tool_find)) }, leadingIcon = { AppIcon(R.drawable.ic_search, null) },
                        onClick = { menu = false; onFind() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.tool_dedupe)) }, leadingIcon = { AppIcon(R.drawable.ic_copy, null) },
                        onClick = { menu = false; vm.removeDuplicates() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.tool_stats)) }, leadingIcon = { AppIcon(R.drawable.ic_stats, null) },
                        onClick = { menu = false; vm.go(Screen.STATS) })
                }
            }
        }

        OutlinedTextField(
            value = options.query,
            onValueChange = vm::setQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            placeholder = { Text(stringResource(R.string.search_cells)) },
            leadingIcon = { AppIcon(R.drawable.ic_search, null) },
            trailingIcon = if (options.query.isNotEmpty()) {
                { ToolbarButton(R.drawable.ic_close, stringResource(R.string.clear_search)) { vm.setQuery("") } }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
        )

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val filterLabel = if (options.filterCol != null && options.filterValue != null)
                "${t.headers.getOrNull(options.filterCol!!) ?: ""}: ${options.filterValue}" else stringResource(R.string.filter)
            FilterChip(selected = options.filterCol != null, onClick = { showFilter = true }, label = { Text(filterLabel, maxLines = 1) },
                leadingIcon = { AppIcon(R.drawable.ic_filter, null, Modifier.width(18.dp)) })
            FilterChip(selected = false, onClick = { editCell = vm.addRow() to 0 }, label = { Text(stringResource(R.string.add_row)) },
                leadingIcon = { AppIcon(R.drawable.ic_add, null, Modifier.width(18.dp)) })
            FilterChip(selected = false, onClick = { showAddColumn = true }, label = { Text(stringResource(R.string.add_column)) },
                leadingIcon = { AppIcon(R.drawable.ic_add, null, Modifier.width(18.dp)) })
        }

        TableView(
            table = t,
            visible = visible,
            sortCol = options.sortCol,
            ascending = options.ascending,
            rowHeight = if (settings.density == Density.COMPACT) 40.dp else 48.dp,
            showRowNumbers = settings.showRowNumbers,
            onCell = { r, c -> editCell = r to c },
            onHeader = vm::toggleSort,
            onHeaderLong = { columnSheet = it },
            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        )
    }

    editCell?.let { (r, c) ->
        if (r < t.rowCount && c < t.columnCount) {
            EditCellSheet(
                column = t.headers[c], rowNumber = r + 1, initial = t.rows[r][c],
                onDismiss = { editCell = null },
                onSave = { vm.setCell(r, c, it); editCell = null },
                onDuplicate = { vm.duplicateRow(r); editCell = null },
                onDelete = { vm.deleteRow(r); editCell = null },
            )
        }
    }
    columnSheet?.let { c ->
        if (c < t.columnCount) {
            ColumnSheet(name = t.headers[c], canDelete = t.columnCount > 1, onDismiss = { columnSheet = null },
                onRename = { vm.renameColumn(c, it); columnSheet = null },
                onDelete = { vm.deleteColumn(c); columnSheet = null })
        }
    }
    if (showAddColumn) AddColumnSheet(onDismiss = { showAddColumn = false }, onAdd = { vm.addColumn(it); showAddColumn = false })
    if (showFilter) FilterSheet(table = t, current = options.filterCol, currentValue = options.filterValue,
        onDismiss = { showFilter = false }, onPick = { col, v -> vm.setFilter(col, v); showFilter = false })
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TableView(
    table: CsvTable,
    visible: List<Int>,
    sortCol: Int?,
    ascending: Boolean,
    rowHeight: Dp,
    showRowNumbers: Boolean,
    onCell: (Int, Int) -> Unit,
    onHeader: (Int) -> Unit,
    onHeaderLong: (Int) -> Unit,
    modifier: Modifier,
) {
    val widths = remember(table.headers, table.rowCount) { columnWidths(table) }
    val numeric = remember(table) { table.headers.indices.map { TableOps.isNumericColumn(table, it) } }
    val rnWidth = 48.dp
    val total = widths.fold(if (showRowNumbers) rnWidth else 0.dp) { a, b -> a + b }
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    LaunchedEffect(sortCol, ascending) { listState.scrollToItem(0) }

    Box(modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
        .background(colors.surfaceContainerLowest)) {
        Box(Modifier.fillMaxSize().horizontalScroll(rememberScrollState())) {
            LazyColumn(state = listState, modifier = Modifier.width(maxOf(total, 0.dp)).fillMaxSize()) {
                stickyHeader {
                    Row(Modifier.background(colors.surfaceVariant)) {
                        if (showRowNumbers) HeaderBox(rnWidth, rowHeight) {
                            Text(stringResource(R.string.row_number_header), color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        }
                        table.headers.forEachIndexed { c, h ->
                            val arrow = if (sortCol == c) (if (ascending) " ▲" else " ▼") else ""
                            val sortDesc = stringResource(R.string.sort_by, h) +
                                if (sortCol == c) ", " + stringResource(if (ascending) R.string.sorted_asc else R.string.sorted_desc) else ""
                            val columnLabel = stringResource(R.string.column_options)
                            Box(
                                Modifier.width(widths[c]).height(rowHeight)
                                    .combinedClickable(onClick = { onHeader(c) }, onLongClick = { onHeaderLong(c) }, role = Role.Button)
                                    .semantics {
                                        contentDescription = sortDesc
                                        customActions = listOf(CustomAccessibilityAction(columnLabel) { onHeaderLong(c); true })
                                    }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(h + arrow, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                itemsIndexed(visible, key = { _, r -> r }) { pos, r ->
                    val row = table.rows[r]
                    Row(Modifier.background(if (pos % 2 == 1) colors.surfaceContainer else colors.surfaceContainerLowest)) {
                        if (showRowNumbers) HeaderBox(rnWidth, rowHeight) {
                            Text((r + 1).toString(), color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        }
                        row.forEachIndexed { c, v ->
                            val desc = stringResource(R.string.cell_description, r + 1, table.headers[c], v.ifEmpty { stringResource(R.string.empty_cell) })
                            Box(
                                Modifier.width(widths[c]).height(rowHeight)
                                    .combinedClickable(onClick = { onCell(r, c) }, role = Role.Button)
                                    .semantics { contentDescription = desc }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = if (numeric[c]) Alignment.CenterEnd else Alignment.CenterStart,
                            ) {
                                Text(v, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
                                    textAlign = if (numeric[c]) TextAlign.End else TextAlign.Start)
                            }
                        }
                    }
                }
                if (visible.isEmpty()) {
                    item {
                        Text(stringResource(R.string.no_rows_match), Modifier.padding(24.dp), color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderBox(width: Dp, height: Dp, content: @Composable () -> Unit) {
    Box(Modifier.width(width).height(height), contentAlignment = Alignment.Center) { content() }
}

/** Width per column from the longest of the header and the first 300 values, in dp. */
private fun columnWidths(t: CsvTable): List<Dp> = t.headers.indices.map { c ->
    val longest = maxOf(t.headers[c].length + 2, t.rows.asSequence().take(300).maxOfOrNull { it[c].length } ?: 0)
    (longest * 8 + 28).coerceIn(80, 260).dp
}
