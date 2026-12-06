package io.github.ddauriz97.documenti.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.ddauriz97.documenti.calendar.CalendarInfo
import io.github.ddauriz97.documenti.calendar.CalendarSync
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.title
import io.github.ddauriz97.documenti.security.AppLock
import io.github.ddauriz97.documenti.share.Sharing
import io.github.ddauriz97.documenti.ui.AppViewModel
import kotlinx.coroutines.launch

/**
 * Finestra di condivisione: scelta dei documenti (se più di uno) e del formato.
 * [names] associa l'id della persona al suo nome.
 */
@Composable
fun ShareDialog(
    vm: AppViewModel,
    documents: List<Document>,
    names: Map<Long, String>,
    preselected: Set<Long>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selected = remember { mutableStateListOf<Long>().apply { addAll(preselected) } }
    var asPdf by remember { mutableStateOf(true) }
    var working by remember { mutableStateOf(false) }
    val chosen = documents.filter { it.id in selected }
    val hasPhotos = chosen.any { it.frontPhoto != null || it.backPhoto != null }

    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text(if (documents.size == 1) "Condividi ${documents[0].title()}" else "Condividi documenti") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (documents.size > 1) {
                    Text("Documenti", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    documents.forEach { doc ->
                        val checked = doc.id in selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(value = checked, role = Role.Checkbox) {
                                    if (it) selected.add(doc.id) else selected.remove(doc.id)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(doc.title(), style = MaterialTheme.typography.bodyLarge)
                                val name = names[doc.personId].orEmpty()
                                if (name.isNotBlank()) {
                                    Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                }
                Text("Formato", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FormatOption("Un unico PDF", "Fronte e retro sulla stessa pagina, un documento per pagina", asPdf) { asPdf = true }
                FormatOption("Foto separate", "Le immagini così come sono salvate", !asPdf) { asPdf = false }
                if (!asPdf && chosen.isNotEmpty() && !hasPhotos) {
                    Text(
                        "I documenti scelti non hanno foto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !working && chosen.isNotEmpty() && (asPdf || hasPhotos),
                onClick = {
                    working = true
                    scope.launch {
                        val result = vm.prepareShare(chosen, asPdf)
                        working = false
                        result.onSuccess { (files, mime) ->
                            onDismiss()
                            AppLock.externalActivity = true
                            Sharing.share(context, files, mime)
                        }.onFailure {
                            Toast.makeText(context, "Non è stato possibile preparare i file", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            ) { Text(if (working) "Preparo…" else "Condividi") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !working) { Text("Annulla") } },
    )
}

@Composable
private fun FormatOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Restituisce una funzione che, quando chiamata, chiede il permesso al calendario
 * se serve, fa scegliere il calendario (solo la prima volta o se [alwaysAsk]) e
 * poi chiama [onReady] con l'id del calendario.
 */
@Composable
fun rememberCalendarRequest(alwaysAsk: Boolean = false, onReady: (Long) -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnReady by rememberUpdatedState(onReady)
    var choices by remember { mutableStateOf<List<CalendarInfo>?>(null) }

    fun proceed() {
        val calendars = CalendarSync.calendars(context)
        val saved = CalendarSync.savedCalendarId(context)
        when {
            calendars.isEmpty() -> Toast.makeText(
                context,
                "Nessun calendario trovato. Apri Google Calendar almeno una volta e riprova.",
                Toast.LENGTH_LONG,
            ).show()
            !alwaysAsk && saved != null && calendars.any { it.id == saved } -> currentOnReady(saved)
            calendars.size == 1 && !alwaysAsk -> {
                CalendarSync.saveCalendarId(context, calendars[0].id)
                currentOnReady(calendars[0].id)
            }
            else -> choices = calendars
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) {
            proceed()
        } else {
            Toast.makeText(context, "Senza il permesso al calendario non posso aggiungere le scadenze", Toast.LENGTH_LONG).show()
        }
    }

    choices?.let { list ->
        val saved = CalendarSync.savedCalendarId(context)
        AlertDialog(
            onDismissRequest = { choices = null },
            title = { Text("In quale calendario?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    list.forEach { cal ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    CalendarSync.saveCalendarId(context, cal.id)
                                    choices = null
                                    currentOnReady(cal.id)
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = cal.id == saved, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(cal.name, style = MaterialTheme.typography.bodyLarge)
                                if (cal.account.isNotBlank() && cal.account != cal.name) {
                                    Text(cal.account, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choices = null }) { Text("Annulla") } },
        )
    }

    return {
        if (CalendarSync.hasPermission(context)) proceed() else permissionLauncher.launch(CalendarSync.PERMISSIONS)
    }
}
