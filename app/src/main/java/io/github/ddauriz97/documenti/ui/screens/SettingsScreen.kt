package io.github.ddauriz97.documenti.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.ddauriz97.documenti.backup.AutoBackup
import io.github.ddauriz97.documenti.backup.InvalidBackupException
import io.github.ddauriz97.documenti.backup.WrongPasswordException
import io.github.ddauriz97.documenti.calendar.CalendarSync
import io.github.ddauriz97.documenti.security.AppLock
import io.github.ddauriz97.documenti.ui.AppViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var busy by remember { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf<CharArray?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showRestoreWarning by remember { mutableStateOf(false) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }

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
                    onSuccess = { "Backup salvato ($it documenti)" },
                    onFailure = { "Non è stato possibile salvare il backup" },
                ),
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        restoreUri = uri
    }

    var calendarName by remember { mutableStateOf(currentCalendarName(context)) }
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
                    if (count > 0) "Scadenze aggiunte al calendario ($count documenti)" else "Nessuna scadenza futura da aggiungere",
                )
            }
        }
    }
    val changeCalendar = rememberCalendarRequest(alwaysAsk = true) {
        calendarName = currentCalendarName(context)
    }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Impostazioni") },
                    navigationIcon = {
                        IconButton(onClick = vm::back) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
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
            SectionTitle("Backup")
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "I documenti esistono solo su questo telefono. Se lo perdi o disinstalli l'app, " +
                            "si perdono anche loro. Salva ogni tanto un backup cifrato e conservalo in un posto sicuro " +
                            "(una chiavetta, il computer, il cloud che preferisci): senza la password nessuno può aprirlo.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { showExportDialog = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Salva backup cifrato")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showRestoreWarning = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Ripristina da backup")
                    }
                }
            }

            SectionTitle("Backup automatico")
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp)) {
                    if (autoEnabled) {
                        Text(
                            "Ogni settimana salvo un backup cifrato nella cartella \"${autoFolder ?: "scelta"}\" " +
                                "e tengo gli ultimi 4.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                autoError != null -> "Ultimo tentativo non riuscito: $autoError"
                                autoLast != null -> "Ultimo backup: " + java.text.DateFormat.getDateTimeInstance(
                                    java.text.DateFormat.MEDIUM,
                                    java.text.DateFormat.SHORT,
                                    java.util.Locale.ITALIAN,
                                ).format(java.util.Date(autoLast))
                                else -> "Primo backup in corso…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (autoError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                AutoBackup.runNow(context)
                                scope.launch { snackbar.showSnackbar("Backup avviato") }
                            }, modifier = Modifier.weight(1f)) { Text("Fallo ora") }
                            OutlinedButton(onClick = {
                                AutoBackup.disable(context)
                                autoRefresh++
                            }, modifier = Modifier.weight(1f)) { Text("Disattiva") }
                        }
                    } else {
                        Text(
                            "Scegli una cartella del telefono (meglio se sincronizzata con il tuo cloud o un computer) " +
                                "e una password: ogni settimana ci salvo un backup cifrato, senza che tu debba ricordartelo.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            AppLock.externalActivity = true
                            folderLauncher.launch(null)
                        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                            Text("Attiva backup automatico")
                        }
                    }
                }
            }

            SectionTitle("Calendario")
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Le scadenze possono essere copiate nel calendario del telefono (per esempio Google Calendar): " +
                            "un evento \"Rinnovare\" nel giorno del promemoria scelto e uno nel giorno della scadenza. " +
                            "Nel calendario finiscono solo il tipo di documento e il nome, mai i numeri.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (calendarName != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Calendario scelto: $calendarName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = addAll, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Event, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Aggiungi tutte le scadenze")
                    }
                    if (calendarName != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = changeCalendar, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                            Text("Cambia calendario")
                        }
                    }
                }
            }

            SectionTitle("Privacy")
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    PrivacyRow(Icons.Outlined.CloudOff, "Nessun accesso a internet", "L'app non ha il permesso di collegarsi alla rete: nessun dato può uscire dal telefono.")
                    PrivacyRow(Icons.Outlined.Shield, "Tutto cifrato", "Database e foto sono cifrati con una chiave custodita nel chip di sicurezza del telefono.")
                    PrivacyRow(Icons.Outlined.ScreenLockPortrait, "Niente screenshot", "Schermate e anteprime nelle app recenti sono bloccate.")
                    PrivacyRow(Icons.Outlined.Lock, "Blocco automatico", "Dopo 30 secondi fuori dall'app serve di nuovo lo sblocco.")
                }
            }

            Text(
                "Documenti di famiglia $version · open source, licenza GPLv3\n" +
                    "Le copie dei documenti non hanno valore legale: servono come promemoria e per compilare moduli.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (showExportDialog) {
        PasswordDialog(
            title = "Password del backup",
            message = "Scegli una password di almeno 8 caratteri. Annotala: senza di lei il backup non si può aprire.",
            confirmTwice = true,
            onDismiss = { showExportDialog = false },
            onConfirm = { password ->
                showExportDialog = false
                exportPassword = password
                AppLock.externalActivity = true
                exportLauncher.launch("documenti-backup-${LocalDate.now()}.docfam")
            },
        )
    }

    pendingFolder?.let { folder ->
        PasswordDialog(
            title = "Password dei backup automatici",
            message = "Scegli una password di almeno 8 caratteri e annotala: servirà per ripristinare i backup.",
            confirmTwice = true,
            onDismiss = { pendingFolder = null },
            onConfirm = { password ->
                pendingFolder = null
                val ok = runCatching { AutoBackup.enable(context, folder, password) }.isSuccess
                password.fill('\u0000')
                autoRefresh++
                scope.launch {
                    snackbar.showSnackbar(if (ok) "Backup automatico attivato" else "Non posso usare questa cartella, scegline un'altra")
                }
            },
        )
    }

    if (showRestoreWarning) {
        AlertDialog(
            onDismissRequest = { showRestoreWarning = false },
            title = { Text("Ripristinare un backup?") },
            text = { Text("Tutti i dati presenti ora nell'app verranno sostituiti con quelli del backup.") },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreWarning = false
                    AppLock.externalActivity = true
                    importLauncher.launch(arrayOf("*/*"))
                }) { Text("Scegli il file") }
            },
            dismissButton = { TextButton(onClick = { showRestoreWarning = false }) { Text("Annulla") } },
        )
    }

    restoreUri?.let { uri ->
        PasswordDialog(
            title = "Password del backup",
            message = "Inserisci la password scelta quando hai salvato il backup.",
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
                            onSuccess = { "Ripristino completato ($it documenti)" },
                            onFailure = {
                                when (it) {
                                    is WrongPasswordException -> "Password errata"
                                    is InvalidBackupException -> "Il file scelto non è un backup valido"
                                    else -> "Non è stato possibile ripristinare il backup"
                                }
                            },
                        ),
                    )
                }
            },
        )
    }
}

private fun currentCalendarName(context: android.content.Context): String? {
    val id = CalendarSync.savedCalendarId(context) ?: return null
    return CalendarSync.calendars(context).firstOrNull { it.id == id }?.name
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
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (confirmTwice) {
                    OutlinedTextField(
                        value = repeat,
                        onValueChange = { repeat = it },
                        label = { Text("Ripeti la password") },
                        singleLine = true,
                        isError = mismatch,
                        supportingText = { if (mismatch) Text("Le password non coincidono") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password.toCharArray()) }, enabled = valid) { Text("Continua") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}
