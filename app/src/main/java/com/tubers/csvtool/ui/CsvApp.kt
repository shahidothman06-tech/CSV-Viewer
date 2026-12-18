package com.tubers.csvtool.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tubers.csvtool.R
import com.tubers.csvtool.data.ExportFormat
import com.tubers.csvtool.ui.screens.ExportSheet
import com.tubers.csvtool.ui.screens.FindReplaceSheet
import com.tubers.csvtool.ui.screens.HomeScreen
import com.tubers.csvtool.ui.screens.SettingsScreen
import com.tubers.csvtool.ui.screens.StatsScreen
import com.tubers.csvtool.ui.screens.ViewerScreen
import kotlinx.coroutines.launch

private val OPEN_TYPES = arrayOf(
    "text/csv", "text/comma-separated-values", "text/tab-separated-values", "text/plain",
    "application/csv", "application/vnd.ms-excel", "application/octet-stream",
)

@Composable
fun CsvApp(vm: CsvViewModel) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val doc by vm.doc.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val visibleRows by vm.visibleRows.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showExport by rememberSaveable { mutableStateOf(false) }
    var showFind by rememberSaveable { mutableStateOf(false) }
    var pendingExport by rememberSaveable { mutableStateOf(ExportFormat.CSV) }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.open(it, persist = true) }
    }
    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*"),
    ) { uri -> uri?.let { vm.exportTo(it, pendingExport) } }

    fun startExport(format: ExportFormat) {
        pendingExport = format
        showExport = false
        createLauncher.launch(vm.suggestedName(format))
    }

    val noFileText = stringResource(R.string.open_a_file_first)
    fun needsFile(block: () -> Unit) {
        if (doc == null) scope.launch { snackbar.showSnackbar(noFileText) } else block()
    }

    message?.let { m ->
        val text = context.getString(m.res, *m.args.toTypedArray())
        LaunchedEffect(m.id) { snackbar.showSnackbar(text); vm.consumeMessage() }
    }

    BackHandler(enabled = screen != Screen.HOME) { vm.back() }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad)) {
            when (screen) {
                Screen.HOME -> HomeScreen(
                    vm = vm,
                    onOpen = { openLauncher.launch(OPEN_TYPES) },
                    onConvert = { needsFile { vm.exportShownRowsOnly = true; showExport = true } },
                    onFind = { needsFile { vm.go(Screen.VIEWER); showFind = true } },
                    onDedupe = { needsFile { vm.go(Screen.VIEWER); vm.removeDuplicates() } },
                    onStats = { needsFile { vm.go(Screen.STATS) } },
                )
                Screen.VIEWER -> ViewerScreen(
                    vm = vm,
                    onExport = { vm.exportShownRowsOnly = true; showExport = true },
                    onSaveAs = { vm.exportShownRowsOnly = false; startExport(ExportFormat.CSV) },
                    onFind = { showFind = true },
                )
                Screen.STATS -> StatsScreen(vm)
                Screen.SETTINGS -> SettingsScreen(vm)
            }
            if (busy) {
                val loading = stringResource(R.string.loading)
                CircularProgressIndicator(
                    Modifier.align(Alignment.Center).semantics { contentDescription = loading },
                )
            }
        }
    }

    if (showExport && doc != null) {
        ExportSheet(
            name = doc!!.name,
            rows = doc!!.table.rowCount,
            shownRows = visibleRows.size,
            columns = doc!!.table.columnCount,
            initial = settings.defaultExport,
            shownOnlyInitial = vm.exportShownRowsOnly,
            onShownOnlyChange = { vm.exportShownRowsOnly = it },
            onDismiss = { showExport = false },
            onSave = { startExport(it) },
            onShare = { format ->
                showExport = false
                scope.launch {
                    val uri = vm.shareFile(format) ?: return@launch
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = format.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        context.startActivity(Intent.createChooser(send, context.getString(R.string.share_chooser)))
                    } catch (e: ActivityNotFoundException) {
                        snackbar.showSnackbar(context.getString(R.string.msg_no_app))
                    }
                }
            },
        )
    }
    if (showFind && doc != null) {
        FindReplaceSheet(vm = vm, onDismiss = { showFind = false })
    }
}
