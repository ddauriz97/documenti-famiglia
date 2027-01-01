package app.familydocs.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Loyalty
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Toys
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.familydocs.R
import app.familydocs.cards.CardCatalog
import app.familydocs.cards.CardCategory
import app.familydocs.cards.CardCodes
import app.familydocs.cards.CardColors
import app.familydocs.cards.CodeLook
import app.familydocs.cards.Money
import app.familydocs.cards.ScannedCode
import app.familydocs.data.CARD_REMINDER_DAYS
import app.familydocs.data.Person
import app.familydocs.data.StoreCard
import app.familydocs.data.isVehicle
import app.familydocs.settings.AppSettings
import app.familydocs.ui.AppViewModel
import app.familydocs.ui.Screen
import app.familydocs.util.Clipboard
import app.familydocs.util.Dates
import app.familydocs.util.ExpiryStatus
import app.familydocs.util.expiryInfo
import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix

private fun cardColor(index: Int): Color = Color(CardColors.ARGB[index.coerceIn(CardColors.ARGB.indices)])

private val ColorNames = listOf(
    R.string.color_blue, R.string.color_red, R.string.color_green, R.string.color_orange, R.string.color_purple,
    R.string.color_teal, R.string.color_pink, R.string.color_navy, R.string.color_brown, R.string.color_gray,
)

private fun categoryIcon(category: CardCategory): ImageVector = when (category) {
    CardCategory.GROCERY -> Icons.Outlined.ShoppingCart
    CardCategory.PHARMACY -> Icons.Outlined.LocalPharmacy
    CardCategory.BEAUTY -> Icons.Outlined.Spa
    CardCategory.FUEL -> Icons.Outlined.LocalGasStation
    CardCategory.FASHION -> Icons.Outlined.Checkroom
    CardCategory.SPORT -> Icons.AutoMirrored.Outlined.DirectionsRun
    CardCategory.HOME -> Icons.Outlined.Home
    CardCategory.TECH -> Icons.Outlined.Tv
    CardCategory.BOOKS -> Icons.AutoMirrored.Outlined.MenuBook
    CardCategory.TOYS -> Icons.Outlined.Toys
    CardCategory.PETS -> Icons.Outlined.Pets
    CardCategory.FOOD -> Icons.Outlined.Restaurant
    CardCategory.TRAVEL -> Icons.Outlined.Train
    CardCategory.OTHER -> Icons.Outlined.Loyalty
}

/** Tessera in miniatura: negozio, intestatario e saldo. */
@Composable
fun StoreCardTile(card: StoreCard, holder: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    // Il giorno della scadenza la tessera vale ancora.
    val expired = (expiryInfo(card.expiryDate, CARD_REMINDER_DAYS)?.daysLeft ?: 0) < 0
    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(1.586f),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor(card.colorIndex), contentColor = Color.White),
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(categoryIcon(CardCatalog.category(card.name)), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.weight(1f))
                if (card.prepaid && card.balance != null) {
                    Text(
                        Money.format(card.balance, Money.currency(card.currency)),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
            Column {
                Text(card.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detail = if (expired) stringResource(R.string.card_expired) else holder
                if (detail.isNotBlank()) {
                    Text(detail, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ---------- Elenco ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(vm: AppViewModel) {
    val cards by vm.cards.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val names = persons.orEmpty().associate { it.id to it.name }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cards_title)) },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.navigate(Screen.CardEdit(null)) },
                // Material nasconde il testo ai lettori di schermo: il nome del pulsante va sull'icona.
                icon = { Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.card_add)) },
                text = { Text(stringResource(R.string.card_add)) },
            )
        },
    ) { padding ->
        val list = cards ?: return@Scaffold
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyMessage(stringResource(R.string.cards_empty_title), stringResource(R.string.cards_empty_text))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(list, key = { it.id }) { card ->
                    StoreCardTile(card, names[card.personId].orEmpty()) { vm.navigate(Screen.CardShow(card.id)) }
                }
            }
        }
    }
}

// ---------- Alla cassa ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardShowScreen(vm: AppViewModel, cardId: Long) {
    val cards by vm.cards.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val card = cards?.firstOrNull { it.id == cardId } ?: return
    val holder = persons?.firstOrNull { it.id == card.personId }?.name
    val format = CardCodes.formatOf(card.format)
    var confirmDelete by remember { mutableStateOf(false) }
    var movement by rememberSaveable { mutableStateOf<Boolean?>(null) }

    MaxBrightness()
    LaunchedEffect(cardId) { vm.markCardUsed(cardId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(card.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (holder != null) {
                            Text(holder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { vm.navigate(Screen.CardEdit(card.id)) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit))
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete))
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CodePanel(card.name, card.code, format, card.colorIndex)

            if (card.prepaid) BalanceCard(card, onSpend = { movement = false }, onTopUp = { movement = true })

            if (card.pin.isNotBlank() || card.expiryDate != null || card.notes.isNotBlank()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        InfoRow(stringResource(R.string.card_pin), card.pin, monospace = true)
                        InfoRow(
                            stringResource(R.string.field_expiry),
                            Dates.format(card.expiryDate),
                            copyValue = null,
                            supporting = expiryInfo(card.expiryDate, CARD_REMINDER_DAYS)
                                ?.takeIf { it.status != ExpiryStatus.OK }
                                ?.let { expiryLabel(it) },
                        )
                        InfoRow(stringResource(R.string.notes), card.notes, copyValue = null)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    movement?.let { topUp ->
        MovementDialog(card, topUp, onDismiss = { movement = null }) { delta ->
            vm.changeCardBalance(card.id, delta)
            movement = null
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.card_delete_title),
            text = stringResource(R.string.card_delete_text, card.name),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                vm.back()
                vm.deleteCard(card)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Riquadro sempre bianco, anche col tema scuro: i lettori delle casse vogliono barre nere su bianco. */
@Composable
private fun CodePanel(name: String, code: String, format: BarcodeFormat?, colorIndex: Int) {
    val context = LocalContext.current
    val label = stringResource(R.string.field_card_number)
    val matrix = remember(code, format) { format?.let { CardCodes.matrix(code, it) } }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(14.dp).background(cardColor(colorIndex)))
        Spacer(Modifier.height(24.dp))
        if (format != null && matrix != null) {
            CodeImage(matrix, CardCodes.isLinear(format), stringResource(R.string.card_code_cd, name))
            Spacer(Modifier.height(16.dp))
        }
        Text(
            code,
            color = Color.Black,
            style = if (matrix == null) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClickLabel = stringResource(R.string.copy_x, label)) { Clipboard.copy(context, label, code) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
        Spacer(Modifier.height(12.dp))
    }
}

/** Disegna il codice con moduli larghi un numero intero di punti dello schermo, così resta nitido. */
@Composable
private fun CodeImage(matrix: BitMatrix, linear: Boolean, description: String, barHeight: Dp = 130.dp, maxSquare: Dp = 300.dp) {
    // Margine bianco richiesto dai lettori: 10 moduli ai lati delle barre, 4 attorno ai codici 2D.
    val quiet = if (linear) 10 else 4
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val available = with(density) { (if (linear) maxWidth else minOf(maxWidth, maxSquare)).toPx() }
        val fit = available / (matrix.width + 2 * quiet)
        val module = if (fit >= 1f) fit.toInt().toFloat() else fit
        val width: Dp = with(density) { (module * matrix.width).toDp() }
        val height: Dp = if (linear) barHeight else with(density) { (module * matrix.height).toDp() }
        Canvas(
            Modifier
                .size(width, height)
                .semantics { contentDescription = description },
        ) {
            val rows = if (linear) 1 else matrix.height
            val rowHeight = if (linear) size.height else module
            for (y in 0 until rows) {
                var x = 0
                while (x < matrix.width) {
                    val start = x
                    while (x < matrix.width && matrix[x, y]) x++
                    if (x > start) {
                        drawRect(Color.Black, Offset(start * module, y * rowHeight), Size((x - start) * module, rowHeight))
                    } else {
                        x++
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(card: StoreCard, onSpend: () -> Unit, onTopUp: () -> Unit) {
    val currency = Money.currency(card.currency)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                stringResource(R.string.card_balance),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                card.balance?.let { Money.format(it, currency) } ?: stringResource(R.string.not_specified),
                style = MaterialTheme.typography.headlineMedium,
            )
            if (card.balance != null && card.balanceAt != null) {
                Text(
                    stringResource(R.string.card_balance_updated, Dates.formatMillis(card.balanceAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onSpend, enabled = (card.balance ?: 0) > 0, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Remove, contentDescription = null)
                    Text(stringResource(R.string.card_spend), modifier = Modifier.padding(start = 8.dp))
                }
                OutlinedButton(onClick = onTopUp, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text(stringResource(R.string.card_top_up), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** Scala dal saldo una spesa, o aggiunge una ricarica, mostrando subito quanto resta. */
@Composable
private fun MovementDialog(card: StoreCard, topUp: Boolean, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    val currency = Money.currency(card.currency)
    val balance = card.balance ?: 0
    var text by rememberSaveable { mutableStateOf("") }
    val amount = Money.parse(text, currency)?.takeIf { it > 0 }
    val tooMuch = !topUp && amount != null && amount > balance
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (topUp) R.string.card_top_up else R.string.card_spend)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.card_amount)) },
                suffix = { Text(currency.symbol) },
                singleLine = true,
                isError = tooMuch || (text.isNotBlank() && amount == null),
                supportingText = {
                    Text(
                        when {
                            tooMuch -> stringResource(R.string.card_too_much, Money.format(balance, currency))
                            amount != null -> stringResource(
                                R.string.card_new_balance, Money.format(if (topUp) balance + amount else balance - amount, currency),
                            )
                            text.isNotBlank() -> stringResource(R.string.card_amount_invalid)
                            else -> stringResource(R.string.card_current_balance, Money.format(balance, currency))
                        },
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { amount?.let { onConfirm(if (topUp) it else -it) } },
                enabled = amount != null && !tooMuch,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ---------- Nuova tessera e modifica ----------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CardEditScreen(vm: AppViewModel, cardId: Long?) {
    val cards by vm.cards.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val country by AppSettings.country.collectAsStateWithLifecycle()
    val all = cards ?: return
    val people = persons?.filter { !it.isVehicle } ?: return
    val existing: StoreCard? = cardId?.let { id -> all.firstOrNull { it.id == id } ?: return }
    val currencyCode = existing?.currency ?: Money.currencyOf(country)
    val currency = Money.currency(currencyCode)

    // Una tessera nuova comincia dalla fotocamera.
    var scanning by rememberSaveable { mutableStateOf(existing == null) }
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var prepaid by rememberSaveable { mutableStateOf(existing?.prepaid ?: false) }
    var code by rememberSaveable { mutableStateOf(existing?.code.orEmpty()) }
    // Codice letto dalla tessera (o già salvato): finché il numero è questo si usa così com'è.
    var knownText by rememberSaveable { mutableStateOf(existing?.code) }
    var knownFormat by rememberSaveable { mutableStateOf(existing?.format) }
    var scanned by rememberSaveable { mutableStateOf(false) }
    /** Aspetto del codice scelto a mano; null = decide l'app. */
    var look by rememberSaveable {
        mutableStateOf(if (existing != null && CardCodes.formatOf(existing.format) == null) CodeLook.NUMBER else null)
    }
    // Foto scelta dalla galleria: si può rivedere mentre si compila, ma non viene salvata.
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var photoOpen by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    var personId by rememberSaveable { mutableStateOf(existing?.personId) }
    /** null = scelto dall'app in base al nome. */
    var color by rememberSaveable { mutableStateOf(existing?.colorIndex) }
    var balanceText by rememberSaveable { mutableStateOf(existing?.balance?.let { Money.toInput(it, currency) }.orEmpty()) }
    var pin by rememberSaveable { mutableStateOf(existing?.pin.orEmpty()) }
    var expiryDate by rememberSaveable { mutableStateOf(existing?.expiryDate) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    var similarTo by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val duplicateMessage = stringResource(R.string.card_duplicate)

    fun useCode(found: ScannedCode, from: Bitmap?) {
        val same = CardCatalog.duplicate(found.text, all, existing?.id)
        if (same != null) {
            Toast.makeText(context, duplicateMessage, Toast.LENGTH_LONG).show()
            if (existing == null) vm.replaceTop(Screen.CardShow(same.id)) else scanning = false
            return
        }
        code = found.text
        knownText = found.text
        knownFormat = found.format.name
        scanned = true
        look = null
        photo = from
        if (existing == null) {
            // Impara dalle tessere già salvate: stesso inizio del codice, probabilmente stesso negozio.
            if (name.isBlank()) {
                CardCatalog.similar(found, all)?.let {
                    name = it.name
                    prepaid = it.prepaid
                    color = it.colorIndex
                    similarTo = it.name
                }
            }
            // Se il negozio usa la tessera sanitaria, il codice dice già di chi è.
            people.firstOrNull { it.fiscalCode.isNotBlank() && it.fiscalCode == found.text }?.let { personId = it.id }
        }
        scanning = false
    }

    if (scanning) {
        CardScanner(
            vm = vm,
            onFound = ::useCode,
            onManual = {
                if (it != null) photo = it
                scanning = false
            },
            onClose = { if (existing == null && code.isBlank()) vm.back() else scanning = false },
        )
        return
    }

    photo?.takeIf { photoOpen }?.let {
        PhotoFullScreen(it) { photoOpen = false }
        return
    }

    val cleanCode = if (code == knownText) code else CardCodes.normalize(code)
    val format = remember(cleanCode, knownText, knownFormat, look) {
        val known = CardCodes.formatOf(knownFormat)?.let { ScannedCode(knownText.orEmpty(), it) }
        CardCodes.chooseFormat(cleanCode, known, look)
    }
    val duplicate = CardCatalog.duplicate(cleanCode, all, existing?.id)
    val drawable = format == null || remember(cleanCode, format) { CardCodes.matrix(cleanCode, format) != null }
    val balance = Money.parse(balanceText, currency)
    val balanceOk = !prepaid || balanceText.isBlank() || balance != null
    val autoColor = CardCatalog.color(name)

    fun save() {
        if (saving) return
        saving = true
        val newBalance = if (prepaid) balance else null
        val base = existing ?: StoreCard(name = "", code = "")
        val card = base.copy(
            name = name.trim(),
            prepaid = prepaid,
            code = cleanCode,
            format = format?.name,
            personId = personId,
            colorIndex = color ?: autoColor,
            balance = newBalance,
            currency = if (prepaid) currencyCode else null,
            balanceAt = when {
                newBalance == null -> null
                newBalance == existing?.balance -> existing.balanceAt
                else -> System.currentTimeMillis()
            },
            pin = if (prepaid) pin.trim() else "",
            expiryDate = expiryDate,
            notes = notes.trim(),
            lastNotifiedDay = existing?.lastNotifiedDay.takeIf { existing?.expiryDate == expiryDate },
        )
        vm.saveCard(card) { id ->
            if (existing == null) vm.replaceTop(Screen.CardShow(id)) else vm.back()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (existing == null) R.string.card_new else R.string.card_edit)) },
                navigationIcon = {
                    IconButton(onClick = vm::back) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cancel)) }
                },
                actions = {
                    TextButton(
                        onClick = ::save,
                        enabled = !saving && name.isNotBlank() && cleanCode.isNotBlank() && drawable && balanceOk,
                    ) { Text(stringResource(R.string.save)) }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            photo?.let { PhotoReview(it) { photoOpen = true } }
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    similarTo = null
                },
                label = { Text(stringResource(R.string.card_store)) },
                placeholder = { Text(stringResource(R.string.card_store_hint)) },
                supportingText = similarTo?.let { { Text(stringResource(R.string.card_similar, it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            val suggestions = CardCatalog.suggest(name)
            if (suggestions.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { SuggestionChip(onClick = { name = it }, label = { Text(it) }) }
                }
            }

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(false to R.string.card_loyalty, true to R.string.card_prepaid).forEachIndexed { i, (value, label) ->
                    SegmentedButton(
                        selected = prepaid == value,
                        onClick = { prepaid = value },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text(stringResource(label)) }
                }
            }

            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text(stringResource(R.string.field_card_number)) },
                isError = cleanCode.isNotBlank() && !drawable,
                supportingText = when {
                    cleanCode.isNotBlank() && !drawable -> ({ Text(stringResource(R.string.card_code_invalid)) })
                    duplicate != null -> ({ Text(stringResource(R.string.card_duplicate_of, duplicate.name)) })
                    else -> null
                },
                trailingIcon = {
                    IconButton(onClick = { scanning = true }) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = stringResource(R.string.card_scan))
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (cleanCode.isNotBlank()) {
                // Un codice letto dalla tessera è già giusto: non c'è niente da chiedere.
                if (!scanned || code != knownText) LookPicker(CardCodes.lookOf(format)) { look = it }
                if (format != null) CodePreview(cleanCode, format)
            }

            if (prepaid) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = balanceText,
                        onValueChange = { balanceText = it },
                        label = { Text(stringResource(R.string.card_balance)) },
                        suffix = { Text(currency.symbol) },
                        isError = !balanceOk,
                        supportingText = if (balanceOk) null else ({ Text(stringResource(R.string.card_amount_invalid)) }),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        label = { Text(stringResource(R.string.card_pin)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    stringResource(R.string.card_balance_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DateField(stringResource(R.string.field_expiry), expiryDate, { expiryDate = it })
            if (people.isNotEmpty()) HolderDropdown(people, personId) { personId = it }

            SectionTitle(stringResource(R.string.card_color))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardColors.ARGB.indices.forEach { index ->
                    ColorDot(index, selected = index == (color ?: autoColor)) { color = index }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.notes)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ColorDot(index: Int, selected: Boolean, onClick: () -> Unit) {
    val name = stringResource(ColorNames[index])
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = name
                this.selected = selected
            }
            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
            .padding(7.dp)
            .clip(CircleShape)
            .background(cardColor(index)),
    )
}

/** Com'è fatto il codice: si vede guardando la tessera, il tipo esatto lo sceglie l'app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LookPicker(selected: CodeLook, onSelect: (CodeLook) -> Unit) {
    val options = listOf(
        CodeLook.BARS to R.string.card_look_bars,
        CodeLook.SQUARE to R.string.card_look_square,
        CodeLook.NUMBER to R.string.card_look_number,
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.card_look), style = MaterialTheme.typography.bodyMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, (look, label) ->
                SegmentedButton(
                    selected = selected == look,
                    onClick = { onSelect(look) },
                    shape = SegmentedButtonDefaults.itemShape(i, options.size),
                    // Senza spunta: tre scritte devono stare anche su schermi stretti.
                    icon = {},
                ) { Text(stringResource(label), maxLines = 1) }
            }
        }
        Text(
            stringResource(R.string.card_look_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Il codice come si vedrà alla cassa, da confrontare con la tessera prima di salvare. */
@Composable
private fun CodePreview(code: String, format: BarcodeFormat) {
    val matrix = remember(code, format) { CardCodes.matrix(code, format) } ?: return
    val caption = stringResource(R.string.card_preview)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CodeImage(matrix, CardCodes.isLinear(format), caption, barHeight = 64.dp, maxSquare = 160.dp)
        Text(caption, color = Color.DarkGray, style = MaterialTheme.typography.bodySmall)
    }
}

/** La foto scelta dalla galleria, sopra i dati da controllare. */
@Composable
private fun PhotoReview(photo: Bitmap, onOpen: () -> Unit) {
    val image = remember(photo) { photo.asImageBitmap() }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClickLabel = stringResource(R.string.card_photo_zoom), onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) {
            Image(image, contentDescription = stringResource(R.string.card_photo_cd), contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }
        Text(
            stringResource(R.string.card_photo_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PhotoFullScreen(photo: Bitmap, onClose: () -> Unit) {
    val image = remember(photo) { photo.asImageBitmap() }
    BackHandler { onClose() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        ZoomableBitmap(image, stringResource(R.string.card_photo_cd))
        IconButton(onClick = onClose, modifier = Modifier.statusBarsPadding().padding(8.dp)) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = Color.White)
        }
    }
}

@Composable
private fun HolderDropdown(people: List<Person>, selected: Long?, onSelect: (Long?) -> Unit) {
    val everyone = stringResource(R.string.card_everyone)
    Dropdown(
        label = stringResource(R.string.card_holder),
        value = people.firstOrNull { it.id == selected }?.name ?: everyone,
        options = listOf<Pair<Long?, String>>(null to everyone) + people.map { it.id to it.name },
        onSelect = onSelect,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Dropdown(label: String, value: String, options: List<Pair<T, String>>, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (option, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
