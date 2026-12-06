package io.github.ddauriz97.documenti.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.ui.AppViewModel
import io.github.ddauriz97.documenti.ui.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailScreen(vm: AppViewModel, personId: Long) {
    val persons by vm.persons.collectAsStateWithLifecycle()
    val documents by vm.documents.collectAsStateWithLifecycle()
    val person = persons?.firstOrNull { it.id == personId } ?: return
    val docs = documents.orEmpty()
        .filter { it.personId == personId }
        .sortedWith(compareBy({ it.docType.ordinal }, { it.createdAt }))
    var confirmDelete by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(person.name) },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
                    }
                },
                actions = {
                    if (docs.isNotEmpty()) {
                        IconButton(onClick = { showShare = true }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Condividi documenti")
                        }
                    }
                    IconButton(onClick = { vm.navigate(Screen.PersonEdit(person.id)) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Modifica")
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Elimina")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.navigate(Screen.DocumentEdit(null, person.id)) },
                icon = { Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = null) },
                text = { Text("Aggiungi documento") },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    PersonAvatar(person, size = 64.dp)
                    Spacer(Modifier.width(16.dp))
                    Text(person.name, style = MaterialTheme.typography.headlineSmall)
                }
            }
            if (person.fiscalCode.isNotBlank()) {
                item(key = "cf") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        InfoRow("Codice fiscale", person.fiscalCode, monospace = true)
                    }
                }
            }
            item(key = "title") { SectionTitle("Documenti") }
            if (docs.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Nessun documento. Aggiungi carta d'identità, tessera sanitaria, " +
                            "patente o passaporto con il pulsante qui sotto.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
            items(docs, key = { it.id }) { doc ->
                DocumentCard(doc) { vm.navigate(Screen.DocumentDetail(doc.id)) }
            }
        }
    }

    if (showShare) {
        ShareDialog(
            vm = vm,
            documents = docs,
            names = mapOf(person.id to person.name),
            preselected = docs.map { it.id }.toSet(),
            onDismiss = { showShare = false },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminare ${person.name}?",
            text = "Verranno eliminati anche tutti i suoi documenti e le foto. L'operazione non si può annullare.",
            confirmLabel = "Elimina",
            onConfirm = {
                vm.back()
                vm.deletePerson(person)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonEditScreen(vm: AppViewModel, personId: Long?) {
    val persons by vm.persons.collectAsStateWithLifecycle()
    val all = persons ?: return
    val existing: Person? = personId?.let { id -> all.firstOrNull { it.id == id } ?: return }

    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var fiscalCode by rememberSaveable { mutableStateOf(existing?.fiscalCode ?: "") }
    var saving by remember { mutableStateOf(false) }
    val fiscalCodeValid = fiscalCode.isEmpty() || fiscalCode.length == 16

    fun save() {
        if (saving) return
        saving = true
        val base = existing ?: Person(name = "", colorIndex = all.size)
        vm.savePerson(base.copy(name = name.trim(), fiscalCode = fiscalCode)) { id ->
            if (existing == null) vm.replaceTop(Screen.PersonDetail(id)) else vm.back()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Nuova persona" else "Modifica persona") },
                navigationIcon = {
                    IconButton(onClick = vm::back) { Icon(Icons.Outlined.Close, contentDescription = "Annulla") }
                },
                actions = {
                    TextButton(onClick = ::save, enabled = name.isNotBlank() && fiscalCodeValid && !saving) {
                        Text("Salva")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome e cognome") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = fiscalCode,
                onValueChange = { value -> fiscalCode = value.uppercase().filter { it.isLetterOrDigit() }.take(16) },
                label = { Text("Codice fiscale (facoltativo)") },
                singleLine = true,
                isError = !fiscalCodeValid,
                supportingText = {
                    if (!fiscalCodeValid) Text("Il codice fiscale ha 16 caratteri (ora ${fiscalCode.length})")
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
