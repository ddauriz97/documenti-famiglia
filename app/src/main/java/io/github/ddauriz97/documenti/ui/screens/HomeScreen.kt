package io.github.ddauriz97.documenti.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.isArchived
import io.github.ddauriz97.documenti.data.isVehicle
import io.github.ddauriz97.documenti.data.soonDays
import io.github.ddauriz97.documenti.data.title
import io.github.ddauriz97.documenti.ui.AppViewModel
import io.github.ddauriz97.documenti.ui.Screen
import io.github.ddauriz97.documenti.util.ExpiryInfo
import io.github.ddauriz97.documenti.util.ExpiryStatus
import io.github.ddauriz97.documenti.util.expiryInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel) {
    val persons by vm.persons.collectAsStateWithLifecycle()
    val allDocuments by vm.documents.collectAsStateWithLifecycle()
    val documents = allDocuments?.filter { !it.isArchived }
    var showAddMenu by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var showShare by remember { mutableStateOf(false) }

    if (!documents.isNullOrEmpty()) NotificationPermissionRequest()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Documenti") },
                actions = {
                    if (persons.orEmpty().any { !it.isVehicle }) {
                        IconButton(onClick = { vm.navigate(Screen.Travel) }) {
                            Icon(Icons.Outlined.FlightTakeoff, contentDescription = "Controllo viaggio")
                        }
                    }
                    if (!documents.isNullOrEmpty()) {
                        IconButton(onClick = { showShare = true }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Condividi documenti")
                        }
                    }
                    IconButton(onClick = { vm.navigate(Screen.Settings) }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Impostazioni e backup")
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            Box {
                ExtendedFloatingActionButton(
                    onClick = { showAddMenu = true },
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("Aggiungi") },
                )
                DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Persona") },
                        leadingIcon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                        onClick = {
                            showAddMenu = false
                            vm.navigate(Screen.PersonEdit(null))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Veicolo") },
                        leadingIcon = { Icon(Icons.Outlined.DirectionsCar, contentDescription = null) },
                        onClick = {
                            showAddMenu = false
                            vm.navigate(Screen.PersonEdit(null, vehicle = true))
                        },
                    )
                }
            }
        },
    ) { padding ->
        val people = persons
        val docs = documents
        when {
            people == null || docs == null -> Unit
            people.isEmpty() -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyMessage(
                    icon = Icons.Outlined.Groups,
                    title = "Inizia dalla famiglia",
                    text = "Aggiungi le persone di casa (e i veicoli), poi i loro documenti. " +
                        "Tutto resta solo su questo telefono, cifrato.",
                )
            }
            else -> HomeList(vm, people, docs, padding)
        }
    }

    val people = persons
    val docs = documents
    if (showShare && people != null && docs != null) {
        val order = people.withIndex().associate { it.value.id to it.index }
        ShareDialog(
            vm = vm,
            documents = docs.sortedWith(compareBy({ order[it.personId] ?: Int.MAX_VALUE }, { it.docType.ordinal })),
            names = people.associate { it.id to it.name },
            preselected = emptySet(),
            onDismiss = { showShare = false },
        )
    }
}

@Composable
private fun HomeList(vm: AppViewModel, people: List<Person>, docs: List<Document>, padding: PaddingValues) {
    val names = people.associate { it.id to it.name }
    val expiring: List<Pair<Document, ExpiryInfo>> = docs
        .mapNotNull { doc ->
            expiryInfo(doc.expiryDate, doc.soonDays())
                ?.takeIf { it.status != ExpiryStatus.OK }
                ?.let { doc to it }
        }
        .sortedBy { it.second.daysLeft }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (expiring.isNotEmpty()) {
            item(key = "title-expiring") { SectionTitle("Da rinnovare") }
            items(expiring, key = { "e" + it.first.id }) { (doc, info) ->
                ExpiringCard(doc, names[doc.personId].orEmpty(), info) {
                    vm.navigate(Screen.DocumentDetail(doc.id))
                }
            }
        }
        val family = people.filter { !it.isVehicle }
        val vehicles = people.filter { it.isVehicle }
        if (family.isNotEmpty()) {
            item(key = "title-family") { SectionTitle("Famiglia") }
            items(family, key = { "p" + it.id }) { person ->
                PersonCard(
                    person = person,
                    documentCount = docs.count { it.personId == person.id },
                    warning = expiring.any { it.first.personId == person.id },
                ) { vm.navigate(Screen.PersonDetail(person.id)) }
            }
        }
        if (vehicles.isNotEmpty()) {
            item(key = "title-vehicles") { SectionTitle("Veicoli") }
            items(vehicles, key = { "v" + it.id }) { vehicle ->
                PersonCard(
                    person = vehicle,
                    documentCount = docs.count { it.personId == vehicle.id },
                    warning = expiring.any { it.first.personId == vehicle.id },
                ) { vm.navigate(Screen.PersonDetail(vehicle.id)) }
            }
        }
    }
}

@Composable
private fun ExpiringCard(document: Document, personName: String, info: ExpiryInfo, onClick: () -> Unit) {
    val expired = info.status == ExpiryStatus.EXPIRED
    val container = if (expired) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
    val content = if (expired) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(docIcon(document.docType), contentDescription = null)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(document.title(), style = MaterialTheme.typography.titleMedium)
                if (personName.isNotBlank()) Text(personName, style = MaterialTheme.typography.bodyMedium)
            }
            Text(info.label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PersonCard(person: Person, documentCount: Int, warning: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PersonAvatar(person)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    (if (person.isVehicle && !person.plate.isNullOrBlank()) "${person.plate} · " else "") +
                        when (documentCount) {
                        0 -> "Nessun documento"
                        1 -> "1 documento"
                        else -> "$documentCount documenti"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (warning) {
                Icon(Icons.Outlined.Warning, contentDescription = "Documenti da rinnovare", tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(4.dp))
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Chiede il permesso per le notifiche una sola volta, quando c'è almeno un documento. */
@Composable
private fun NotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("app", Context.MODE_PRIVATE)
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted && !prefs.getBoolean("notifiche_chieste", false)) {
            prefs.edit().putBoolean("notifiche_chieste", true).apply()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
