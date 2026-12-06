package io.github.ddauriz97.documenti.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.R
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.Person
import io.github.ddauriz97.documenti.data.docType
import io.github.ddauriz97.documenti.data.isArchived
import io.github.ddauriz97.documenti.data.isVehicle
import io.github.ddauriz97.documenti.data.soonDays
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
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var showShare by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }

    if (!documents.isNullOrEmpty()) NotificationPermissionRequest()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.home_title)) },
                actions = {
                    if (persons.orEmpty().any { !it.isVehicle }) {
                        IconButton(onClick = { vm.navigate(Screen.Travel) }) {
                            Icon(Icons.Outlined.FlightTakeoff, contentDescription = stringResource(R.string.travel_check))
                        }
                    }
                    if (!documents.isNullOrEmpty()) {
                        IconButton(onClick = { showShare = true }) {
                            Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.share_documents))
                        }
                    }
                    IconButton(onClick = { vm.navigate(Screen.Settings) }) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings_and_backup))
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
                    text = { Text(stringResource(R.string.add)) },
                )
                DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_person)) },
                        leadingIcon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                        onClick = {
                            showAddMenu = false
                            vm.navigate(Screen.PersonEdit(null))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_vehicle)) },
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
                    title = stringResource(R.string.empty_title),
                    text = stringResource(R.string.empty_text),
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
    val withExpiry: List<Pair<Document, ExpiryInfo>> = docs
        .mapNotNull { doc -> expiryInfo(doc.expiryDate, doc.soonDays())?.let { doc to it } }
        .sortedBy { it.second.daysLeft }
    val expiring = withExpiry.filter { it.second.status != ExpiryStatus.OK }
    val next = withExpiry.firstOrNull { it.second.daysLeft >= 0 }
    val family = people.filter { !it.isVehicle }
    val vehicles = people.filter { it.isVehicle }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "hero") {
            HomeHero(
                familyCount = family.size,
                vehicleCount = vehicles.size,
                documentCount = docs.size,
                toRenew = expiring.size,
                next = next?.let { (doc, info) -> Triple(doc, names[doc.personId].orEmpty(), info) },
            )
        }
        if (expiring.isNotEmpty()) {
            item(key = "title-expiring") { SectionTitle(stringResource(R.string.section_to_renew)) }
            items(expiring, key = { "e" + it.first.id }) { (doc, info) ->
                ExpiringCard(doc, names[doc.personId].orEmpty(), info) {
                    vm.navigate(Screen.DocumentDetail(doc.id))
                }
            }
        }
        if (family.isNotEmpty()) {
            item(key = "title-family") { SectionTitle(stringResource(R.string.section_family)) }
            items(family, key = { "p" + it.id }) { person ->
                PersonCard(
                    person = person,
                    documentCount = docs.count { it.personId == person.id },
                    warning = expiring.any { it.first.personId == person.id },
                ) { vm.navigate(Screen.PersonDetail(person.id)) }
            }
        }
        if (vehicles.isNotEmpty()) {
            item(key = "title-vehicles") { SectionTitle(stringResource(R.string.section_vehicles)) }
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

/** Riquadro iniziale: stato della famiglia a colpo d'occhio, con un'illustrazione. */
@Composable
private fun HomeHero(
    familyCount: Int,
    vehicleCount: Int,
    documentCount: Int,
    toRenew: Int,
    next: Triple<Document, String, ExpiryInfo>?,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.red < 0.5f
    val start = if (dark) Color(0xFF0F4A45) else Color(0xFF1B6A63)
    val end = if (dark) Color(0xFF1E6B62) else Color(0xFF2E9C8C)
    val onHero = Color.White
    val counts = buildList {
        if (familyCount > 0) add(pluralStringResource(R.plurals.hero_people, familyCount, familyCount))
        if (vehicleCount > 0) add(pluralStringResource(R.plurals.hero_vehicles, vehicleCount, vehicleCount))
        add(pluralStringResource(R.plurals.documents_count, documentCount, documentCount))
    }.joinToString(" · ")

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(start, end))),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = onHero.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.hero_private),
                            style = MaterialTheme.typography.labelMedium,
                            color = onHero.copy(alpha = 0.8f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (toRenew == 0) stringResource(R.string.hero_all_good) else pluralStringResource(R.plurals.hero_to_renew, toRenew, toRenew),
                        style = MaterialTheme.typography.headlineSmall,
                        color = onHero,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(counts, style = MaterialTheme.typography.bodyMedium, color = onHero.copy(alpha = 0.9f))
                }
                Spacer(Modifier.width(8.dp))
                CardsIllustration(
                    Modifier.size(width = 96.dp, height = 88.dp),
                    cardColor = Color.White,
                    accent = start,
                    badge = Color(0xFFFFB870),
                    warning = toRenew > 0,
                )
            }
            Spacer(Modifier.height(14.dp))
            // La prossima scadenza occupa tutta la larghezza del riquadro e va a capo se serve.
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(onHero.copy(alpha = 0.16f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Event, contentDescription = null, tint = onHero, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    if (next == null) {
                        stringResource(R.string.hero_no_expiry)
                    } else {
                        val (doc, person, info) = next
                        val what = if (person.isNotBlank()) stringResource(R.string.calendar_of, docTitle(doc), person) else docTitle(doc)
                        stringResource(R.string.hero_next, what, expiryLabel(info).replaceFirstChar { it.lowercase() })
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = onHero,
                )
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(docIcon(document.docType), contentDescription = null)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(docTitle(document), style = MaterialTheme.typography.titleMedium)
                if (personName.isNotBlank()) Text(personName, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(8.dp))
            Text(expiryLabel(info), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PersonCard(person: Person, documentCount: Int, warning: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PersonAvatar(person)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleMedium)
                val count = if (documentCount == 0) {
                    stringResource(R.string.no_documents)
                } else {
                    pluralStringResource(R.plurals.documents_count, documentCount, documentCount)
                }
                Text(
                    (if (person.isVehicle && !person.plate.isNullOrBlank()) "${person.plate} · " else "") + count,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (warning) {
                Icon(Icons.Outlined.Warning, contentDescription = stringResource(R.string.documents_to_renew_cd), tint = MaterialTheme.colorScheme.error)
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
