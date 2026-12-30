package app.familydocs.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.familydocs.R
import app.familydocs.data.DocType
import app.familydocs.data.Document
import app.familydocs.data.Person
import app.familydocs.data.docType
import app.familydocs.data.isArchived
import app.familydocs.data.isVehicle
import app.familydocs.data.soonDays
import app.familydocs.ids.Countries
import app.familydocs.ids.IdValidators
import app.familydocs.ui.AppViewModel
import app.familydocs.util.Clipboard
import app.familydocs.util.Dates
import app.familydocs.util.ExpiryInfo
import app.familydocs.util.ExpiryStatus
import app.familydocs.util.expiryInfo
import app.familydocs.util.findActivity
import kotlin.math.abs

val AvatarColors = listOf(
    Color(0xFF2E7D6F),
    Color(0xFF5C6BC0),
    Color(0xFFD9764A),
    Color(0xFF8E5BA8),
    Color(0xFF3D8FC7),
    Color(0xFFC2547A),
)

fun docIcon(type: DocType): ImageVector = when (type) {
    DocType.CARTA_IDENTITA -> Icons.Outlined.Badge
    DocType.PASSAPORTO -> Icons.Outlined.Flight
    DocType.PATENTE -> Icons.Outlined.DirectionsCar
    DocType.TESSERA_SANITARIA -> Icons.Outlined.LocalHospital
    DocType.PERMESSO_SOGGIORNO -> Icons.Outlined.Public
    DocType.VISTO -> Icons.Outlined.TravelExplore
    DocType.TESSERA_FISCALE -> Icons.Outlined.AccountBalance
    DocType.TESSERA_ELETTORALE -> Icons.Outlined.HowToVote
    DocType.CERTIFICATO_NASCITA -> Icons.Outlined.ChildCare
    DocType.LIBRETTO -> Icons.AutoMirrored.Outlined.MenuBook
    DocType.ASSICURAZIONE -> Icons.Outlined.Shield
    DocType.BOLLO -> Icons.Outlined.Receipt
    DocType.REVISIONE -> Icons.Outlined.TaskAlt
    DocType.TAGLIANDO -> Icons.Outlined.Build
    DocType.ALTRO -> Icons.Outlined.Description
}

/** Nome del documento nella lingua dell'app (o il nome scelto per "Altro"). */
@Composable
fun docTitle(document: Document): String =
    if (document.docType == DocType.ALTRO && document.customTitle.isNotBlank()) {
        document.customTitle
    } else {
        stringResource(document.docType.label)
    }

@Composable
fun expiryLabel(info: ExpiryInfo): String {
    val left = info.daysLeft
    return when {
        left < -1 -> pluralStringResource(R.plurals.expired_days_ago, (-left).toInt(), (-left).toInt())
        left == -1L -> stringResource(R.string.expired_yesterday)
        left == 0L -> stringResource(R.string.expires_today)
        left == 1L -> stringResource(R.string.expires_tomorrow)
        info.status == ExpiryStatus.SOON -> pluralStringResource(R.plurals.expires_in_days, left.toInt(), left.toInt())
        else -> stringResource(R.string.expires_on, Dates.format(info.expiry))
    }
}

@Composable
fun reminderLabel(days: Int): String = when (days) {
    0 -> stringResource(R.string.reminder_none)
    7 -> stringResource(R.string.reminder_week)
    15 -> stringResource(R.string.reminder_15)
    30 -> stringResource(R.string.reminder_1m)
    60 -> stringResource(R.string.reminder_2m)
    90 -> stringResource(R.string.reminder_3m)
    180 -> stringResource(R.string.reminder_6m)
    else -> stringResource(R.string.reminder_days, days)
}

/** Messaggio sotto un numero personale, secondo l'esito del controllo. */
@Composable
fun idCheckMessage(result: Int): String? = when (result) {
    IdValidators.VALID -> stringResource(R.string.id_valid)
    IdValidators.BAD_FORMAT -> stringResource(R.string.id_bad_format)
    IdValidators.BAD_CHECKSUM -> stringResource(R.string.id_bad_checksum)
    else -> null
}

@Composable
fun PersonAvatar(person: Person, size: Dp = 44.dp) {
    Avatars.find(person.avatar)?.let {
        AvatarImage(it, size)
        return
    }
    val color = AvatarColors[abs(person.colorIndex) % AvatarColors.size]
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        if (person.isVehicle) {
            Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
        } else {
            Text(
                text = person.name.trim().take(1).uppercase(),
                color = Color.White,
                style = if (size > 50.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun DocIconBox(type: DocType) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(docIcon(type), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp),
    )
}

@Composable
fun ExpiryBadge(document: Document) {
    val info = expiryInfo(document.expiryDate, document.soonDays()) ?: return
    val (background, foreground) = when (info.status) {
        ExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        ExpiryStatus.SOON -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ExpiryStatus.OK -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = background, shape = RoundedCornerShape(50)) {
        Text(
            text = expiryLabel(info),
            color = foreground,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun DocumentCard(document: Document, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            DocIconBox(document.docType)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(docTitle(document), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false))
                    document.country?.let {
                        Text(" " + Countries.flag(it), style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (document.number.isNotBlank()) {
                    Text(
                        document.number,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (document.isArchived) {
                    Text(
                        stringResource(R.string.replaced_on, Dates.formatMillis(document.archivedAt)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (document.expiryDate != null) {
                    Spacer(Modifier.height(6.dp))
                    ExpiryBadge(document)
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Riga con etichetta e valore: un tocco copia il valore. */
@Composable
fun InfoRow(
    label: String,
    value: String,
    copyValue: String? = value,
    monospace: Boolean = false,
    supporting: String? = null,
) {
    if (value.isBlank()) return
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = copyValue != null) { Clipboard.copy(context, label, copyValue!!) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = if (monospace) FontFamily.Monospace else null,
            )
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }
        }
        if (copyValue != null) {
            Icon(
                Icons.Outlined.ContentCopy,
                contentDescription = stringResource(R.string.copy_x, label),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun rememberPhoto(vm: AppViewModel, name: String?): ImageBitmap? {
    val state = produceState<ImageBitmap?>(initialValue = null, name) {
        value = name?.let { vm.loadPhoto(it) }
    }
    return state.value
}

@Composable
fun PhotoBox(
    vm: AppViewModel,
    name: String?,
    description: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val bitmap = rememberPhoto(vm, name)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(enabled = onClick != null && name != null) { onClick?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        when {
            bitmap != null -> {
                Image(bitmap, contentDescription = description, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                overlay()
            }
            name != null -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            else -> Icon(Icons.Outlined.Image, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun PdfTile(
    label: String,
    onClick: (() -> Unit)?,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(enabled = onClick != null) { onClick?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.PictureAsPdf,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(36.dp),
            )
            Text("PDF", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        overlay()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, value: Long?, onChange: (Long?) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = Dates.format(value),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Outlined.Event, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable { open = true },
        )
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = value?.let { it * DAY_MS })
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange(state.selectedDateMillis?.let { Math.floorDiv(it, DAY_MS) })
                    open = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                Row {
                    if (value != null) {
                        TextButton(onClick = {
                            onChange(null)
                            open = false
                        }) { Text(stringResource(R.string.date_remove)) }
                    }
                    TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) }
                }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

private const val DAY_MS = 86_400_000L

/** Campo che mostra un Paese (bandiera e nome) e apre la scelta tra tutti i Paesi. */
@Composable
fun CountryField(label: String, code: String, home: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = Countries.label(code),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable { open = true },
        )
    }
    if (open) {
        CountryPickerDialog(home = home, selected = code, onDismiss = { open = false }, onPick = {
            onChange(it)
            open = false
        })
    }
}

@Composable
fun CountryPickerDialog(home: String, selected: String?, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val all = remember(home) { Countries.all(home) }
    val filtered = remember(query, all) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) all else all.filter { Countries.name(it).lowercase().contains(q) || it.lowercase() == q }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_country)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(filtered, key = { it }) { code ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPick(code) }
                                .background(if (code == selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(Countries.flag(code), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(12.dp))
                            Text(Countries.name(code), style = MaterialTheme.typography.bodyLarge)
                        }
                        if (code == home && query.isBlank()) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) { Text(confirmLabel, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * Illustrazione di tessere sovrapposte, disegnata a mano (nessuna immagine esterna).
 * [warning] mostra un piccolo segnale ambra al posto della spunta.
 */
@Composable
fun CardsIllustration(
    modifier: Modifier = Modifier,
    cardColor: Color = Color.White,
    accent: Color = MaterialTheme.colorScheme.primary,
    badge: Color = MaterialTheme.colorScheme.tertiary,
    warning: Boolean = false,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cardW = w * 0.72f
        val cardH = cardW / 1.586f
        val center = Offset(w * 0.5f, h * 0.52f)
        val radius = CornerRadius(cardH * 0.12f)

        fun DrawScope.card(angle: Float, dx: Float, dy: Float, alpha: Float, details: Boolean) {
            rotate(angle, pivot = Offset(center.x + dx, center.y + dy)) {
                val topLeft = Offset(center.x + dx - cardW / 2, center.y + dy - cardH / 2)
                drawRoundRect(cardColor.copy(alpha = alpha), topLeft, Size(cardW, cardH), radius)
                if (details) {
                    val photo = cardH * 0.42f
                    drawRoundRect(
                        accent.copy(alpha = 0.85f),
                        Offset(topLeft.x + cardW * 0.09f, topLeft.y + cardH * 0.22f),
                        Size(photo * 0.82f, photo),
                        CornerRadius(photo * 0.18f),
                    )
                    val lineX = topLeft.x + cardW * 0.42f
                    listOf(0.28f to 0.44f, 0.46f to 0.34f, 0.62f to 0.24f).forEachIndexed { i, (y, len) ->
                        drawRoundRect(
                            accent.copy(alpha = if (i == 0) 0.8f else 0.35f),
                            Offset(lineX, topLeft.y + cardH * y),
                            Size(cardW * len, cardH * 0.07f),
                            CornerRadius(cardH * 0.035f),
                        )
                    }
                    drawRoundRect(
                        accent.copy(alpha = 0.18f),
                        Offset(topLeft.x + cardW * 0.09f, topLeft.y + cardH * 0.8f),
                        Size(cardW * 0.82f, cardH * 0.06f),
                        CornerRadius(cardH * 0.03f),
                    )
                }
            }
        }

        card(-14f, -w * 0.06f, -h * 0.08f, 0.28f, false)
        card(-5f, -w * 0.02f, -h * 0.03f, 0.5f, false)
        card(6f, w * 0.03f, h * 0.04f, 1f, true)

        val badgeR = cardH * 0.2f
        val badgeCenter = Offset(center.x + cardW * 0.42f, center.y - cardH * 0.36f)
        drawCircle(if (warning) badge else cardColor, badgeR, badgeCenter)
        val stroke = badgeR * 0.22f
        val ink = if (warning) cardColor else accent
        if (warning) {
            drawLine(ink, badgeCenter - Offset(0f, badgeR * 0.45f), badgeCenter + Offset(0f, badgeR * 0.1f), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(ink, stroke * 0.6f, badgeCenter + Offset(0f, badgeR * 0.45f))
        } else {
            drawLine(ink, badgeCenter + Offset(-badgeR * 0.42f, 0f), badgeCenter + Offset(-badgeR * 0.1f, badgeR * 0.32f), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(ink, badgeCenter + Offset(-badgeR * 0.1f, badgeR * 0.32f), badgeCenter + Offset(badgeR * 0.45f, -badgeR * 0.3f), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable
fun EmptyMessage(title: String, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(180.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            CardsIllustration(
                Modifier.size(150.dp),
                cardColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                accent = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Schermo al massimo della luminosità e sempre acceso finché la schermata resta aperta. */
@Composable
fun MaxBrightness() {
    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        val previous = window?.attributes?.screenBrightness
        window?.let {
            val params = it.attributes
            params.screenBrightness = 1f
            it.attributes = params
        }
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            window?.let {
                val params = it.attributes
                params.screenBrightness = previous ?: -1f
                it.attributes = params
            }
        }
    }
}

/**
 * Esegue un'azione che usa la fotocamera, chiedendo prima il permesso. Serve anche per aprire l'app
 * fotocamera: da quando l'app dichiara il permesso (per leggere le tessere), Android lo pretende.
 */
@Composable
fun rememberCameraRequest(): (() -> Unit) -> Unit {
    val context = LocalContext.current
    val denied = stringResource(R.string.camera_needed)
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pending?.invoke() else Toast.makeText(context, denied, Toast.LENGTH_LONG).show()
        pending = null
    }
    return { action ->
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            action()
        } else {
            pending = action
            launcher.launch(Manifest.permission.CAMERA)
        }
    }
}

internal fun cameraTempFile(context: android.content.Context): java.io.File =
    java.io.File(java.io.File(context.cacheDir, "camera").apply { mkdirs() }, "scatto.jpg")

internal fun cameraTempUri(context: android.content.Context): android.net.Uri =
    androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cameraTempFile(context))
