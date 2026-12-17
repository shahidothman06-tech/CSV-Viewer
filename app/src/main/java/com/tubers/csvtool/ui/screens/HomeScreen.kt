package com.tubers.csvtool.ui.screens

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tubers.csvtool.R
import com.tubers.csvtool.ui.CsvViewModel
import com.tubers.csvtool.ui.Screen
import com.tubers.csvtool.ui.components.AppIcon
import com.tubers.csvtool.ui.components.SectionTitle
import com.tubers.csvtool.ui.components.ToolbarButton

@Composable
fun HomeScreen(
    vm: CsvViewModel,
    onOpen: () -> Unit,
    onConvert: () -> Unit,
    onFind: () -> Unit,
    onDedupe: () -> Unit,
    onStats: () -> Unit,
) {
    val recents by vm.recents.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_table), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() })
                Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ToolbarButton(R.drawable.ic_settings, stringResource(R.string.settings)) { vm.go(Screen.SETTINGS) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigAction(R.drawable.ic_folder, stringResource(R.string.open_file), primary = true, modifier = Modifier.weight(1f), onClick = onOpen)
            BigAction(R.drawable.ic_add, stringResource(R.string.new_csv), primary = false, modifier = Modifier.weight(1f), onClick = vm::newFile)
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(stringResource(R.string.recent_files), Modifier.semantics { heading() })
            if (recents.isEmpty()) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.no_recent_files), Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            recents.forEach { f ->
                Card(
                    onClick = { vm.open(Uri.parse(f.uri)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                            Text(f.name.substringAfterLast('.', "CSV").uppercase().take(4), style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.recent_meta, f.rows, f.columns), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ToolbarButton(R.drawable.ic_close, stringResource(R.string.remove_from_recents)) { vm.forgetRecent(f.uri) }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(stringResource(R.string.tools), Modifier.semantics { heading() })
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolCard(R.drawable.ic_convert, R.string.tool_convert, R.string.tool_convert_desc, Modifier.weight(1f), onConvert)
                ToolCard(R.drawable.ic_search, R.string.tool_find, R.string.tool_find_desc, Modifier.weight(1f), onFind)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolCard(R.drawable.ic_copy, R.string.tool_dedupe, R.string.tool_dedupe_desc, Modifier.weight(1f), onDedupe)
                ToolCard(R.drawable.ic_stats, R.string.tool_stats, R.string.tool_stats_desc, Modifier.weight(1f), onStats)
            }
        }
        Text(stringResource(R.string.no_data_collected), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.size(8.dp))
    }
}

@Composable
private fun BigAction(@DrawableRes icon: Int, label: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = if (primary) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
    else CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    Card(onClick = onClick, modifier = modifier.heightIn(min = 88.dp), colors = colors,
        border = if (primary) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppIcon(icon, null)
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ToolCard(@DrawableRes icon: Int, title: Int, desc: Int, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier.heightIn(min = 110.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppIcon(icon, null, Modifier.size(22.dp))
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
