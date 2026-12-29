package ac.mdiq.podcini.ui.screens.prefscreens

import ac.mdiq.podcini.PodciniApp.Companion.forceRestart
import ac.mdiq.podcini.R
import ac.mdiq.podcini.config.automation.AutomationAuth
import ac.mdiq.podcini.config.settings.KuchusenExport
import ac.mdiq.podcini.ui.screens.PopMode
import ac.mdiq.podcini.ui.screens.defaultNavKey
import ac.mdiq.podcini.ui.screens.navTo
import ac.mdiq.podcini.ui.sk.*
import ac.mdiq.podcini.ui.sk.m3.Checkbox
import ac.mdiq.podcini.utils.Logs
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream

private const val TAG = "KuchusenUiScreen"

/** The 白い熊 空中線 UI page inside the settings. The page itself is [SkUiScreen]. */
@Composable
fun KuchusenUiScreen() {
    SkUiScreen(
        onBack = { if (!pfNavBack()) navTo(defaultNavKey, PopMode.Clear) },
        onOpenAppSettings = {
            // The app's own settings are the portal, one step back from here; the drawer's long press opens the page without it.
            pfBackStack.clear()
            pfBackStack.add(PFNav.Portal)
        },
    )
}

/** The page's Export / Import section: the state of the last export, the panel, and the automation rows. */
@Composable
internal fun BackupSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dirName by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var warn by remember { mutableStateOf(false) }
    var showPanel by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch(Dispatchers.IO) {
            val dir = KuchusenExport.exportDir(context)
            val name = dir?.name ?: KuchusenExport.dirUri(context)?.lastPathSegment
            val newest = if (dir == null) null else KuchusenExport.latestExport(context)
            val text = when {
                dir == null -> context.getString(R.string.kuchusen_eim_warn_nodir)
                newest == null -> context.getString(R.string.kuchusen_eim_warn_none)
                else -> context.getString(R.string.kuchusen_eim_last, KuchusenExport.formatTimestamp(newest.lastModified()))
            }
            withContext(Dispatchers.Main) { dirName = name; status = text; warn = newest == null }
        }
    }
    LaunchedEffect(Unit) { refresh() }

    ActionRow(stringResource(R.string.kuchusen_eim_row_title), Icons.Rounded.ImportExport, SkRole.ICON_SHARE, main = true, opens = true) { showPanel = true }
    RowNote(status, warn = warn)
    // Backup automation lives with backup, so that every sister app looks the same.
    AutomationRows()

    if (showPanel) EximPanelDialog(
        dirName = dirName, status = status, warn = warn, onRefresh = { refresh() }, onDismiss = { showPanel = false },
        onCloseChain = {
            // Acknowledging success closes the whole chain, down to the app's main page.
            showPanel = false
            pfBackStack.clear()
            pfBackStack.add(PFNav.Portal)
            navTo(defaultNavKey, PopMode.Clear)
        })
}

// ---- 保存復元 automation (headless export, driven by 白い熊 自由作業盤 and 白い熊 応用管理) ----------

private fun hasAllFilesAccess(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

@Composable
private fun AutomationRows() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(AutomationAuth.isEnabled(context)) }
    var requireToken by remember { mutableStateOf(AutomationAuth.isTokenRequired(context)) }
    // Read lazily: the token generates itself on first read, and there is no reason to mint one for
    // a row 白い熊 is not being shown.
    var token by remember { mutableStateOf(if (requireToken) AutomationAuth.token(context) else "") }
    var showRegen by remember { mutableStateOf(false) }
    var filesAccess by remember { mutableStateOf(hasAllFilesAccess()) }
    // The grant screen returns no result — re-read the real state when we come back from it.
    val grantLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        filesAccess = hasAllFilesAccess()
    }

    // On out of the box since contract v2: the case this serves is a freshly wiped phone where
    // nobody has configured anything yet.
    ToggleRow(stringResource(R.string.kuchusen_auto_title), enabled, stringResource(R.string.kuchusen_auto_sum), icon = Icons.Rounded.SettingsRemote, tint = SkRole.ICON_CALL) { on ->
        enabled = on
        AutomationAuth.setEnabled(context, on)
    }
    // The token is opt-in: a pasted secret cannot survive a wipe, so it is not the gate.
    ToggleRow(stringResource(R.string.kuchusen_auto_require_token), requireToken, stringResource(R.string.kuchusen_auto_require_token_sum), icon = Icons.Rounded.Key, tint = SkRole.ICON_BLOCK) { on ->
        requireToken = on
        AutomationAuth.setTokenRequired(context, on)
        if (on && token.isEmpty()) token = AutomationAuth.token(context)
    }
    // The token itself is shown only while it is being asked for.
    if (requireToken) {
        val copied = stringResource(R.string.kuchusen_auto_token_copied)
        val name = stringResource(R.string.kuchusen_auto_token)
        ActionRow("$name  ${AutomationAuth.abbreviated(token)}", Icons.Rounded.ContentCopy, SkRole.ICON_SHARE, description = stringResource(R.string.kuchusen_auto_token_hint)) {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(name, token))
            SkToast.show(copied)
        }
        ActionRow(stringResource(R.string.kuchusen_auto_regen), Icons.Rounded.RestartAlt, destructive = true, opens = true) { showRegen = true }
    }
    // Without All-files access an automation run cannot honour its own target directory.
    if (!filesAccess) ActionRow(stringResource(R.string.kuchusen_auto_files_grant), Icons.Rounded.Warning, SkRole.WARNING, description = stringResource(R.string.kuchusen_auto_files_warn), opens = true) {
        runCatching {
            grantLauncher.launch(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, "package:${context.packageName}".toUri()))
        }.onFailure { grantLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
    }

    if (showRegen) SkDialog(
        onDismiss = { showRegen = false }, title = stringResource(R.string.kuchusen_auto_regen_title), icon = Icons.Rounded.RestartAlt, iconTint = SkUi.color(SkRole.PILL_DESTRUCTIVE),
        buttons = {
            SkPill(stringResource(R.string.cancel_label)) { showRegen = false }
            SkPill(stringResource(R.string.kuchusen_auto_regen), main = true, destructive = true) { token = AutomationAuth.regenerate(context); showRegen = false }
        },
    ) { Text(stringResource(R.string.kuchusen_auto_regen_body)) }
}

// ---- Export / Import -----------------------------------------------------------------------------

private class EximInfo(val title: String, val body: String, val isImport: Boolean, val mustRestart: Boolean = false)

/**
 * What an export or import came to: "✓ Export finished" (OK closes the whole chain) or "✓ Import
 * finished" (Later closes the chain, Restart now starts the app again).
 */
@Composable
private fun EximInfoDialog(info: EximInfo, onCloseChain: () -> Unit, onRestart: () -> Unit) = SkDialog(
    // Only its buttons close it: a stray tap must not swallow the word that a restart is needed.
    onDismiss = { }, title = info.title, icon = Icons.Rounded.CheckCircle, iconTint = SkUi.color(SkRole.STATE_GOOD),
    buttons = {
        when {
            // A restored database is live only after the restart — "Later" would run the
            // app against a file that is no longer the one it opened.
            info.mustRestart -> SkPill(stringResource(R.string.kuchusen_eim_restart_now), main = true) { onRestart() }
            info.isImport -> {
                SkPill(stringResource(R.string.kuchusen_eim_restart_later)) { onCloseChain() }
                SkPill(stringResource(R.string.kuchusen_eim_restart_now), main = true) { onRestart() }
            }
            else -> SkPill(stringResource(R.string.kuchusen_eim_ok), main = true) { onCloseChain() }
        }
    },
) { Text(info.body) }

@Composable
private fun EximPanelDialog(dirName: String?, status: String, warn: Boolean,
                            onRefresh: () -> Unit, onDismiss: () -> Unit, onCloseChain: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    // While set, overrides the page-level status line inside the panel (progress/failure messages).
    var localStatus by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    // Every category starts ticked — exporting everything is the common case.
    val checks = remember { mutableStateMapOf<KuchusenExport.Cat, Boolean>().apply { KuchusenExport.Cat.entries.forEach { put(it, true) } } }
    var selectAll by remember { mutableStateOf(true) }
    var infoDialog by remember { mutableStateOf<EximInfo?>(null) }
    var pendingExportCats by remember { mutableStateOf<Set<KuchusenExport.Cat>>(emptySet()) }
    var pendingExportName by remember { mutableStateOf("") }

    val dirPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            KuchusenExport.setDirUri(context, uri)
            localStatus = null
            onRefresh()
        }
    }

    fun selectedCats(): Set<KuchusenExport.Cat> = KuchusenExport.Cat.entries.filter { checks[it] == true }.toSet()

    fun runExport(cats: Set<KuchusenExport.Cat>, displayName: String, openOutput: () -> OutputStream) {
        busy = true
        localStatus = context.getString(R.string.kuchusen_eim_exporting) to false
        scope.launch(Dispatchers.IO) {
            try {
                // The same progress the automation path broadcasts, shown in the panel.
                KuchusenExport.export(cats, openOutput) { localStatus = it.text to false }
                withContext(Dispatchers.Main) {
                    localStatus = null
                    onRefresh()
                    infoDialog = EximInfo(context.getString(R.string.kuchusen_eim_export_done_title),
                        context.getString(R.string.kuchusen_eim_export_done_body, cats.size, displayName), isImport = false)
                }
            } catch (e: Exception) {
                Logs(TAG, e, "settings export failed")
                withContext(Dispatchers.Main) {
                    localStatus = context.getString(R.string.kuchusen_eim_export_failed, e.message ?: e.javaClass.simpleName) to true
                }
            } finally { withContext(Dispatchers.Main) { busy = false } }
        }
    }

    val saveAsPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri != null) runExport(pendingExportCats, pendingExportName) {
            context.contentResolver.openOutputStream(uri) ?: throw IOException("could not open $pendingExportName for writing")
        }
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val cats = selectedCats()
            busy = true
            localStatus = context.getString(R.string.kuchusen_eim_importing) to false
            scope.launch(Dispatchers.IO) {
                try {
                    val result = KuchusenExport.import(cats) {
                        context.contentResolver.openInputStream(uri) ?: throw IOException("could not open the import file")
                    }
                    withContext(Dispatchers.Main) {
                        localStatus = null
                        onRefresh()
                        infoDialog = EximInfo(context.getString(R.string.kuchusen_eim_import_done_title),
                            context.getString(R.string.kuchusen_eim_import_done_body, result.summary),
                            isImport = true, mustRestart = result.databaseRestored)
                    }
                } catch (e: Exception) {
                    Logs(TAG, e, "settings import failed")
                    withContext(Dispatchers.Main) {
                        localStatus = context.getString(R.string.kuchusen_eim_import_failed, e.message ?: e.javaClass.simpleName) to true
                    }
                } finally { withContext(Dispatchers.Main) { busy = false } }
            }
        }
    }

    fun onExportClicked() {
        val cats = selectedCats()
        if (cats.isEmpty()) {
            localStatus = context.getString(R.string.kuchusen_eim_none_selected) to true
            return
        }
        val name = KuchusenExport.exportFileName()
        val dir = KuchusenExport.exportDir(context)
        if (dir == null) {
            // No directory configured — fall back to a save-as picker.
            pendingExportCats = cats
            pendingExportName = name
            saveAsPicker.launch(name)
            return
        }
        runExport(cats, name) {
            val file = dir.createFile("application/zip", name) ?: throw IOException("could not create $name in the export directory")
            context.contentResolver.openOutputStream(file.uri) ?: throw IOException("could not open $name for writing")
        }
    }

    fun onImportClicked() {
        val cats = selectedCats()
        if (cats.isEmpty()) {
            localStatus = context.getString(R.string.kuchusen_eim_none_selected) to true
            return
        }
        importPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
    }

    infoDialog?.let { EximInfoDialog(it, onCloseChain = onCloseChain, onRestart = { forceRestart() }) }

    SkDialog(
        onDismiss = { if (!busy) onDismiss() }, title = stringResource(R.string.kuchusen_eim_title), icon = Icons.Rounded.ImportExport, iconTint = SkUi.color(SkRole.ICON_SHARE), wide = true,
        buttons = {
            SkPill(stringResource(R.string.cancel_label), enabled = !busy) { onDismiss() }
            SkPill(stringResource(R.string.kuchusen_eim_import_label), enabled = !busy, icon = Icons.Rounded.FileDownload, iconTint = SkUi.color(SkRole.ICON_CALL)) { onImportClicked() }
            SkPill(stringResource(R.string.kuchusen_eim_export_label), enabled = !busy, main = true, icon = Icons.Rounded.FileUpload, iconTint = SkUi.color(SkRole.ICON_SHARE)) { onExportClicked() }
        },
    ) {
        Text(stringResource(R.string.kuchusen_eim_desc), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(bottom = 10.dp))
        SkPill(dirName ?: stringResource(R.string.kuchusen_eim_dir_unset), icon = Icons.Rounded.Storage, iconTint = SkUi.color(SkRole.ICON_MESSAGE), opens = true, enabled = !busy, destructive = dirName == null) {
            dirPicker.launch(KuchusenExport.dirUri(context))
        }
        val (statusText, statusWarn) = localStatus ?: (status to warn)
        Text(statusText, color = SkUi.color(if (statusWarn) SkRole.WARNING else SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        SkDivider()
        CategoryRow(stringResource(R.string.kuchusen_eim_select_all), selectAll, bold = true) { checked ->
            selectAll = checked
            KuchusenExport.Cat.entries.forEach { checks[it] = checked }
        }
        KuchusenExport.Cat.entries.forEach { cat -> CategoryRow(stringResource(cat.labelRes), checks[cat] == true) { checks[cat] = it } }
    }
}

@Composable
private fun CategoryRow(label: String, checked: Boolean, bold: Boolean = false, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontSize = labelSp(), modifier = Modifier.weight(1f))
        Checkbox(checked = checked, onCheckedChange = onChange)
    }
}
