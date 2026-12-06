package io.github.ddauriz97.documenti.ui.screens

import android.widget.Toast
import android.graphics.RectF
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.ddauriz97.documenti.share.ShareEntry
import io.github.ddauriz97.documenti.util.Dates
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
import io.github.ddauriz97.documenti.R
import androidx.compose.ui.res.stringResource
import io.github.ddauriz97.documenti.security.AppLock
import io.github.ddauriz97.documenti.share.Sharing
import io.github.ddauriz97.documenti.ui.AppViewModel
import kotlinx.coroutines.launch

/**
 * Finestra di condivisione: scelta dei documenti (se più di uno), del formato,
 * di una filigrana e, volendo, delle parti da oscurare.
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
    var watermark by remember { mutableStateOf("") }
    var addDate by remember { mutableStateOf(true) }
    var redact by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var redactContent by remember { mutableStateOf<List<ShareEntry>?>(null) }
    val chosen = documents.filter { it.id in selected }

    val noImages = stringResource(R.string.share_no_images)
    val failed = stringResource(R.string.share_failed)
    val readFailed = stringResource(R.string.share_read_failed)

    fun watermarkText(): String? {
        val text = watermark.trim()
        if (text.isBlank()) return null
        return if (addDate) "$text · ${Dates.formatNumeric(Dates.today())}" else text
    }

    fun finish(content: List<ShareEntry>, redactions: List<List<RectF>>) {
        working = true
        scope.launch {
            val result = vm.buildShare(content, asPdf, watermarkText(), redactions)
            working = false
            result.onSuccess { (files, mime) ->
                onDismiss()
                AppLock.externalActivity = true
                Sharing.share(context, files, mime)
            }.onFailure {
                Toast.makeText(
                    context,
                    if (!asPdf) noImages else failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    redactContent?.let { content ->
        RedactDialog(
            images = content.flatMap { it.images },
            onCancel = { redactContent = null },
            onDone = { areas ->
                redactContent = null
                finish(content, areas)
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = {
            Text(
                if (documents.size == 1) stringResource(R.string.share_title_one, docTitle(documents[0])) else stringResource(R.string.share_title_many),
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (documents.size > 1) {
                    Text(stringResource(R.string.share_documents_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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
                                Text(docTitle(doc), style = MaterialTheme.typography.bodyLarge)
                                val name = names[doc.personId].orEmpty()
                                if (name.isNotBlank()) {
                                    Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                }
                Text(stringResource(R.string.share_format), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FormatOption(stringResource(R.string.share_pdf), stringResource(R.string.share_pdf_desc), asPdf) { asPdf = true }
                FormatOption(stringResource(R.string.share_images), stringResource(R.string.share_images_desc), !asPdf) { asPdf = false }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text(stringResource(R.string.share_protection), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = watermark,
                    onValueChange = { watermark = it.take(60) },
                    label = { Text(stringResource(R.string.watermark)) },
                    placeholder = { Text(stringResource(R.string.watermark_hint)) },
                    supportingText = { Text(stringResource(R.string.watermark_desc)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (watermark.isNotBlank()) {
                    CheckRow(stringResource(R.string.watermark_date), addDate) { addDate = it }
                }
                CheckRow(stringResource(R.string.redact_option), redact) { redact = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !working && chosen.isNotEmpty(),
                onClick = {
                    working = true
                    scope.launch {
                        val loaded = vm.loadShareContent(chosen)
                        working = false
                        loaded.onSuccess { content ->
                            if (redact && content.any { it.images.isNotEmpty() }) redactContent = content else finish(content, emptyList())
                        }.onFailure {
                            Toast.makeText(context, readFailed, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            ) {
                Text(
                    stringResource(
                        when {
                            working -> R.string.preparing
                            redact -> R.string.next
                            else -> R.string.share
                        },
                    ),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !working) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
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
            calendars.isEmpty() -> Toast.makeText(context, context.getString(R.string.calendar_none_found), Toast.LENGTH_LONG).show()
            !alwaysAsk && saved != null && calendars.any { it.id == saved } -> currentOnReady(saved)
            calendars.size == 1 && !alwaysAsk -> {
                CalendarSync.saveCalendarId(context, calendars[0].id, calendarLabel(calendars[0]))
                currentOnReady(calendars[0].id)
            }
            else -> choices = calendars
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) {
            proceed()
        } else {
            Toast.makeText(context, context.getString(R.string.calendar_permission_needed), Toast.LENGTH_LONG).show()
        }
    }

    choices?.let { list ->
        val saved = CalendarSync.savedCalendarId(context)
        AlertDialog(
            onDismissRequest = { choices = null },
            title = { Text(stringResource(R.string.calendar_choose)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    list.forEach { cal ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    CalendarSync.saveCalendarId(context, cal.id, calendarLabel(cal))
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
            dismissButton = { TextButton(onClick = { choices = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    return {
        if (CalendarSync.hasPermission(context)) proceed() else permissionLauncher.launch(CalendarSync.PERMISSIONS)
    }
}

/** Nome mostrato di un calendario: nome e account, se diversi. */
fun calendarLabel(cal: io.github.ddauriz97.documenti.calendar.CalendarInfo): String =
    if (cal.account.isNotBlank() && cal.account != cal.name) "${cal.name} (${cal.account})" else cal.name
