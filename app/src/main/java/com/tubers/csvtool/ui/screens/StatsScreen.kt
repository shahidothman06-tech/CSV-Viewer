package com.tubers.csvtool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tubers.csvtool.R
import com.tubers.csvtool.data.TableOps
import com.tubers.csvtool.ui.CsvViewModel
import com.tubers.csvtool.ui.components.BackTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(vm: CsvViewModel) {
    val doc by vm.doc.collectAsStateWithLifecycle()
    val d = doc ?: return
    val stats by produceState(initialValue = emptyList<TableOps.ColumnStats>(), d.table) {
        value = withContext(Dispatchers.Default) { TableOps.stats(d.table) }
    }
    Column(Modifier.fillMaxSize()) {
        BackTopBar(stringResource(R.string.stats_title), stringResource(R.string.summary_all, d.table.rowCount, d.table.columnCount), onBack = { vm.back() })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(stats) { s ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            AssistChip(onClick = {}, enabled = false, label = { Text(stringResource(if (s.numeric) R.string.type_number else R.string.type_text)) })
                        }
                        val items = buildList {
                            if (s.numeric) {
                                add(R.string.stat_sum to TableOps.formatNumber(s.sum ?: 0.0))
                                add(R.string.stat_average to (s.average?.let(TableOps::formatNumber) ?: "—"))
                                add(R.string.stat_min to (s.min?.let(TableOps::formatNumber) ?: "—"))
                                add(R.string.stat_max to (s.max?.let(TableOps::formatNumber) ?: "—"))
                            }
                            add(R.string.stat_filled to "")
                            add(R.string.stat_unique to s.unique.toString())
                            if (!s.numeric) add(R.string.stat_most_common to (s.mostCommon ?: "—"))
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items.forEach { (label, v) ->
                                Column(Modifier.widthIn(min = 80.dp, max = 160.dp)) {
                                    Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(if (label == R.string.stat_filled) stringResource(R.string.stat_filled_value, s.filled, s.total) else v,
                                        style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
