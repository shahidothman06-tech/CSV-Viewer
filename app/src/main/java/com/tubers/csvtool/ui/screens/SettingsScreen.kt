package com.tubers.csvtool.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tubers.csvtool.R
import com.tubers.csvtool.data.AppSettings
import com.tubers.csvtool.data.DelimiterChoice
import com.tubers.csvtool.data.Density
import com.tubers.csvtool.data.EncodingChoice
import com.tubers.csvtool.data.ExportFormat
import com.tubers.csvtool.data.ThemeMode
import com.tubers.csvtool.ui.CsvViewModel
import com.tubers.csvtool.ui.components.BackTopBar
import com.tubers.csvtool.ui.components.SectionTitle

@Composable
fun SettingsScreen(vm: CsvViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val policyUrl = stringResource(R.string.privacy_policy_url)
    val supportEmail = stringResource(R.string.support_email)
    fun set(t: (AppSettings) -> AppSettings) = vm.updateSettings(t)

    Column(Modifier.fillMaxSize()) {
        BackTopBar(stringResource(R.string.settings), onBack = { vm.back() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {

            Group(stringResource(R.string.appearance)) {
                Choice(stringResource(R.string.theme), ThemeMode.entries, s.theme,
                    { stringResource(when (it) { ThemeMode.SYSTEM -> R.string.theme_system; ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark }) }) { v -> set { it.copy(theme = v) } }
                HorizontalDivider()
                Choice(stringResource(R.string.table_density), Density.entries, s.density,
                    { stringResource(if (it == Density.COMPACT) R.string.density_compact else R.string.density_comfortable) }) { v -> set { it.copy(density = v) } }
                HorizontalDivider()
                Toggle(stringResource(R.string.show_row_numbers), stringResource(R.string.show_row_numbers_desc), s.showRowNumbers) { v -> set { it.copy(showRowNumbers = v) } }
            }

            Group(stringResource(R.string.opening_files)) {
                Choice(stringResource(R.string.delimiter), DelimiterChoice.entries, s.delimiter, {
                    stringResource(when (it) {
                        DelimiterChoice.AUTO -> R.string.delim_auto; DelimiterChoice.COMMA -> R.string.delim_comma
                        DelimiterChoice.SEMICOLON -> R.string.delim_semicolon; DelimiterChoice.TAB -> R.string.delim_tab; DelimiterChoice.PIPE -> R.string.delim_pipe
                    })
                }) { v -> set { it.copy(delimiter = v) } }
                HorizontalDivider()
                Choice(stringResource(R.string.encoding), EncodingChoice.entries, s.encoding,
                    { if (it == EncodingChoice.AUTO) stringResource(R.string.enc_auto) else it.charsetName!! }) { v -> set { it.copy(encoding = v) } }
                HorizontalDivider()
                Toggle(stringResource(R.string.first_row_header), stringResource(R.string.first_row_header_desc), s.firstRowIsHeader) { v -> set { it.copy(firstRowIsHeader = v) } }
                Text(stringResource(R.string.settings_apply_next_open), Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                Toggle(stringResource(R.string.auto_save), stringResource(R.string.auto_save_desc), s.autoSave) { v -> set { it.copy(autoSave = v) } }
            }

            Group(stringResource(R.string.export)) {
                Choice(stringResource(R.string.default_export), ExportFormat.entries, s.defaultExport, { stringResource(it.labelRes()) }) { v -> set { it.copy(defaultExport = v) } }
            }

            Group(stringResource(R.string.privacy_data)) {
                Toggle(stringResource(R.string.keep_recents), stringResource(R.string.keep_recents_desc), s.keepRecents) { v -> set { it.copy(keepRecents = v) } }
                if (policyUrl.isNotBlank()) {
                    HorizontalDivider()
                    LinkRow(stringResource(R.string.privacy_policy)) { context.openUri(Uri.parse(policyUrl)) }
                }
                HorizontalDivider()
                LinkRow(stringResource(R.string.clear_app_data), danger = true) { confirmClear = true }
            }

            Group(stringResource(R.string.about)) {
                LinkRow(stringResource(R.string.rate_app)) {
                    context.openUri(Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}"))
                }
                if (supportEmail.isNotBlank()) {
                    HorizontalDivider()
                    LinkRow(stringResource(R.string.send_feedback)) {
                        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$supportEmail"))
                            .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
                        context.startSafely(i)
                    }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.version), Modifier.weight(1f))
                    Text(context.versionName(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_app_data_title)) },
            text = { Text(stringResource(R.string.clear_app_data_body)) },
            confirmButton = { TextButton(onClick = { confirmClear = false; vm.clearAppData() }) { Text(stringResource(R.string.clear)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(title, Modifier.semantics { heading() })
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column { content() }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: @Composable (T) -> String, onPick: (T) -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> FilterChip(selected = o == selected, onClick = { onPick(o) }, label = { Text(label(o)) },
                modifier = Modifier.heightIn(min = 48.dp)) }
        }
    }
}

@Composable
private fun Toggle(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange)
        .padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun LinkRow(title: String, danger: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun Context.startSafely(i: Intent) {
    try { startActivity(i) } catch (e: ActivityNotFoundException) {
        android.widget.Toast.makeText(this, R.string.msg_no_app, android.widget.Toast.LENGTH_SHORT).show()
    }
}

private fun Context.openUri(uri: Uri) = startSafely(Intent(Intent.ACTION_VIEW, uri))

private fun Context.versionName(): String = runCatching {
    val info = if (Build.VERSION.SDK_INT >= 33) packageManager.getPackageInfo(packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
    else @Suppress("DEPRECATION") packageManager.getPackageInfo(packageName, 0)
    info.versionName ?: ""
}.getOrDefault("")
