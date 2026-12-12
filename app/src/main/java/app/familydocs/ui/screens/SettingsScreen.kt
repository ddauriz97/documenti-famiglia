package app.familydocs.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.familydocs.R
import app.familydocs.backup.AutoBackup
import app.familydocs.backup.InvalidBackupException
import app.familydocs.backup.WrongPasswordException
import app.familydocs.calendar.CalendarSync
import app.familydocs.security.AppLock
import app.familydocs.settings.AppSettings
import app.familydocs.settings.ThemeMode
import app.familydocs.ui.AppViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Pagina delle versioni: la apre il browser, l'app non usa internet. */
/** true se l'app è stata installata dal Google Play Store. */
private fun installedFromPlay(context: android.content.Context): Boolean = runCatching {
    val pm = context.packageManager
    val installer = if (android.os.Build.VERSION.SDK_INT >= 30) {
        pm.getInstallSourceInfo(context.packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION")
        pm.getInstallerPackageName(context.packageName)
    }
    installer == "com.android.vending"
}.getOrDefault(false)

private const val RELEASES_URL = "https://github.com/ddauriz97/documenti-famiglia/releases/latest"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val theme by AppSettings.theme.collectAsStateWithLifecycle()
    val home by AppSettings.country.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf<CharArray?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showRestoreWarning by remember { mutableStateOf(false) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    val res = context.resources

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val password = exportPassword
        exportPassword = null
        if (uri == null || password == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = vm.exportBackup(uri, password)
            busy = false
            snackbar.showSnackbar(
                result.fold(
                    onSuccess = { res.getQuantityString(R.plurals.backup_saved, it, it) },
                    onFailure = { context.getString(R.string.backup_save_failed) },
                ),
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        restoreUri = uri
    }

    val fromPlayStore = remember { installedFromPlay(context) }
    var calendarName by remember { mutableStateOf(currentCalendarName(context)) }
    var calendarId by remember { mutableStateOf(CalendarSync.savedCalendarId(context)) }
    var autoRefresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { autoRefresh++ }
    val autoEnabled = remember(autoRefresh) { AutoBackup.isEnabled(context) }
    val autoFolder = remember(autoRefresh) { AutoBackup.folderName(context) }
    val autoLast = remember(autoRefresh) { AutoBackup.lastBackup(context) }
    val autoError = remember(autoRefresh) { AutoBackup.lastError(context) }
    var pendingFolder by remember { mutableStateOf<Uri?>(null) }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        pendingFolder = uri
    }
    val addAll = rememberCalendarRequest { calendarId ->
        calendarName = currentCalendarName(context)
        busy = true
        vm.addAllToCalendar(calendarId) { count ->
            busy = false
            scope.launch {
                snackbar.showSnackbar(
                    if (count > 0) {
                        res.getQuantityString(R.plurals.calendar_added_count, count, count)
                    } else {
                        context.getString(R.string.calendar_nothing_future)
                    },
                )
            }
        }
    }
    var moveTo by remember { mutableStateOf<Long?>(null) }
    val changeCalendar = rememberCalendarRequest(alwaysAsk = true) { newId ->
        val oldId = calendarId
        calendarName = currentCalendarName(context)
        calendarId = newId
        // Se prima ne era scelto un altro, propone di spostare le scadenze già inserite.
        if (oldId != null && oldId != newId) moveTo = newId
    }

    moveTo?.let { newId ->
        AlertDialog(
            onDismissRequest = { moveTo = null },
            title = { Text(stringResource(R.string.calendar_move_title)) },
            text = { Text(stringResource(R.string.calendar_move_text)) },
            dismissButton = { TextButton(onClick = { moveTo = null }) { Text(stringResource(R.string.calendar_move_no)) } },
            confirmButton = { TextButton(onClick = {
                moveTo = null
                busy = true
                vm.moveCalendarEvents(newId) { count ->
                    busy = false
                    scope.launch {
                        snackbar.showSnackbar(
                            if (count > 0) res.getQuantityString(R.plurals.calendar_moved_count, count, count)
                            else context.getString(R.string.calendar_nothing_to_move),
                        )
                    }
                }
            }) { Text(stringResource(R.string.calendar_move)) } },
        )
    }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }
    val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val cardShape = RoundedCornerShape(20.dp)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(R.string.settings_title)) },
                    navigationIcon = {
                        IconButton(onClick = vm::back) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                )
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionTitle(stringResource(R.string.settings_appearance))
            Card(shape = cardShape, colors = cardColors) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeChip(stringResource(R.string.theme_system), Icons.Outlined.BrightnessAuto, theme == ThemeMode.SYSTEM) {
                            AppSettings.setTheme(context, ThemeMode.SYSTEM)
                        }
                        ThemeChip(stringResource(R.string.theme_light), Icons.Outlined.LightMode, theme == ThemeMode.LIGHT) {
                            AppSettings.setTheme(context, ThemeMode.LIGHT)
                        }
                        ThemeChip(stringResource(R.string.theme_dark), Icons.Outlined.DarkMode, theme == ThemeMode.DARK) {
                            AppSettings.setTheme(context, ThemeMode.DARK)
                        }
                    }
                    CountryField(stringResource(R.string.settings_country), home, home, { AppSettings.setCountry(context, it) })
                    Text(
                        stringResource(R.string.settings_country_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (Build.VERSION.SDK_INT >= 33) {
                        OutlinedButton(
                            onClick = {
                                AppLock.externalActivity = true
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Language, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_language))
                        }
                    }
                    Text(
                        stringResource(R.string.settings_language_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SectionTitle(stringResource(R.string.settings_backup))
            Card(shape = cardShape, colors = cardColors) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.backup_text), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { showExportDialog = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.backup_save))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { showRestoreWarning = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.backup_restore))
                    }
                }
            }

            SectionTitle(stringResource(R.string.auto_backup_title))
            Card(shape = cardShape, colors = cardColors) {
                Column(Modifier.padding(16.dp)) {
                    if (autoEnabled) {
                        Text(
                            stringResource(R.string.auto_backup_on, autoFolder ?: stringResource(R.string.auto_folder_default)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                autoError != null -> stringResource(R.string.auto_backup_error, autoError)
                                autoLast != null -> stringResource(
                                    R.string.auto_backup_last,
                                    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
                                        .format(java.util.Date(autoLast)),
                                )
                                else -> stringResource(R.string.auto_backup_first)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (autoError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        val started = stringResource(R.string.auto_backup_started)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                AutoBackup.runNow(context)
                                scope.launch { snackbar.showSnackbar(started) }
                            }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.auto_backup_now)) }
                            OutlinedButton(onClick = {
                                AutoBackup.disable(context)
                                autoRefresh++
                            }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.auto_backup_disable)) }
                        }
                    } else {
                        Text(stringResource(R.string.auto_backup_off_text), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            AppLock.externalActivity = true
                            folderLauncher.launch(null)
                        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.auto_backup_enable))
                        }
                    }
                }
            }

            SectionTitle(stringResource(R.string.settings_calendar))
            Card(shape = cardShape, colors = cardColors) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.calendar_text), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.calendar_used),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                calendarName ?: stringResource(R.string.calendar_not_chosen),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        TextButton(onClick = changeCalendar, enabled = !busy) {
                            Text(stringResource(if (calendarId != null) R.string.calendar_change_short else R.string.calendar_choose_short))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = addAll, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Event, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.calendar_add_all))
                    }
                }
            }

            SectionTitle(stringResource(R.string.settings_updates))
            Card(shape = cardShape, colors = cardColors) {
                Column(Modifier.padding(16.dp)) {
                    // Installata da Google Play: gli aggiornamenti arrivano dallo store (e le regole di Play
                    // non permettono di rimandare a download esterni).
                    if (fromPlayStore) {
                        Text(stringResource(R.string.updates_text_play, version), style = MaterialTheme.typography.bodyMedium)
                        return@Column
                    }
                    Text(stringResource(R.string.updates_text, version), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            AppLock.externalActivity = true
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.SystemUpdate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.updates_button))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.updates_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SectionTitle(stringResource(R.string.settings_privacy))
            Card(shape = cardShape, colors = cardColors) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    PrivacyRow(Icons.Outlined.CloudOff, stringResource(R.string.privacy_offline_title), stringResource(R.string.privacy_offline_text))
                    PrivacyRow(Icons.Outlined.Shield, stringResource(R.string.privacy_encrypted_title), stringResource(R.string.privacy_encrypted_text))
                    PrivacyRow(Icons.Outlined.ScreenLockPortrait, stringResource(R.string.privacy_screenshots_title), stringResource(R.string.privacy_screenshots_text))
                    PrivacyRow(Icons.Outlined.Lock, stringResource(R.string.privacy_autolock_title), stringResource(R.string.privacy_autolock_text))
                }
            }

            Text(
                stringResource(R.string.about_text, version),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (showExportDialog) {
        PasswordDialog(
            title = stringResource(R.string.backup_password_title),
            message = stringResource(R.string.backup_password_new),
            confirmTwice = true,
            onDismiss = { showExportDialog = false },
            onConfirm = { password ->
                showExportDialog = false
                exportPassword = password
                AppLock.externalActivity = true
                exportLauncher.launch("documents-backup-${LocalDate.now()}.docfam")
            },
        )
    }

    pendingFolder?.let { folder ->
        val enabledMessage = stringResource(R.string.auto_backup_enabled)
        val folderError = stringResource(R.string.auto_backup_folder_error)
        PasswordDialog(
            title = stringResource(R.string.auto_backup_password_title),
            message = stringResource(R.string.auto_backup_password_text),
            confirmTwice = true,
            onDismiss = { pendingFolder = null },
            onConfirm = { password ->
                pendingFolder = null
                val ok = runCatching { AutoBackup.enable(context, folder, password) }.isSuccess
                password.fill('\u0000')
                autoRefresh++
                scope.launch { snackbar.showSnackbar(if (ok) enabledMessage else folderError) }
            },
        )
    }

    if (showRestoreWarning) {
        AlertDialog(
            onDismissRequest = { showRestoreWarning = false },
            title = { Text(stringResource(R.string.restore_title)) },
            text = { Text(stringResource(R.string.restore_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreWarning = false
                    AppLock.externalActivity = true
                    importLauncher.launch(arrayOf("*/*"))
                }) { Text(stringResource(R.string.choose_file)) }
            },
            dismissButton = { TextButton(onClick = { showRestoreWarning = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    restoreUri?.let { uri ->
        PasswordDialog(
            title = stringResource(R.string.backup_password_title),
            message = stringResource(R.string.backup_password_restore),
            confirmTwice = false,
            onDismiss = { restoreUri = null },
            onConfirm = { password ->
                restoreUri = null
                busy = true
                scope.launch {
                    val result = vm.importBackup(uri, password)
                    busy = false
                    snackbar.showSnackbar(
                        result.fold(
                            onSuccess = { res.getQuantityString(R.plurals.restore_done, it, it) },
                            onFailure = {
                                context.getString(
                                    when (it) {
                                        is WrongPasswordException -> R.string.wrong_password
                                        is InvalidBackupException -> R.string.invalid_backup
                                        else -> R.string.restore_failed
                                    },
                                )
                            },
                        ),
                    )
                }
            },
        )
    }
}

@Composable
private fun ThemeChip(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
    )
}

/** Nome del calendario scelto: quello attuale se si può leggere, altrimenti quello salvato al momento della scelta. */
private fun currentCalendarName(context: android.content.Context): String? {
    val id = CalendarSync.savedCalendarId(context) ?: return null
    val live = CalendarSync.calendars(context).firstOrNull { it.id == id }
    return live?.let { calendarLabel(it) } ?: CalendarSync.savedCalendarName(context)
}

@Composable
private fun PrivacyRow(icon: ImageVector, title: String, text: String) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PasswordDialog(
    title: String,
    message: String,
    confirmTwice: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    val tooShort = confirmTwice && password.length < 8
    val mismatch = confirmTwice && repeat.isNotEmpty() && repeat != password
    val valid = password.isNotEmpty() && !tooShort && (!confirmTwice || repeat == password)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (confirmTwice) {
                    OutlinedTextField(
                        value = repeat,
                        onValueChange = { repeat = it },
                        label = { Text(stringResource(R.string.password_repeat)) },
                        singleLine = true,
                        isError = mismatch,
                        supportingText = { if (mismatch) Text(stringResource(R.string.password_mismatch)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password.toCharArray()) }, enabled = valid) { Text(stringResource(R.string.continue_)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
