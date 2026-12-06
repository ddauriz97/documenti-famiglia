package io.github.ddauriz97.documenti.ui.screens

import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.ddauriz97.documenti.R
import androidx.compose.ui.res.stringResource
import io.github.ddauriz97.documenti.share.ShareImage
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val RedactAccent = Color(0xFF6CB8FF)

/**
 * Oscuramento prima della condivisione: per ogni immagine si trascina il dito
 * per coprire con un rettangolo nero le parti da non mandare.
 * Restituisce, per ogni immagine, le zone coperte (coordinate da 0 a 1).
 */
@Composable
fun RedactDialog(
    images: List<ShareImage>,
    onCancel: () -> Unit,
    onDone: (List<List<RectF>>) -> Unit,
) {
    val areas = remember { images.map { mutableStateListOf<RectF>() } }
    var index by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler { if (index > 0) index-- else onCancel() }
        val image = images[index]
        val bitmap = remember(image) { image.bitmap.asImageBitmap() }
        val current = areas[index]
        var dragStart by remember(index) { mutableStateOf<Offset?>(null) }
        var dragEnd by remember(index) { mutableStateOf<Offset?>(null) }

        Column(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .systemBarsPadding(),
        ) {
            Text(
                stringResource(R.string.redact_instructions, index + 1, images.size),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            )
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                val boxW = constraints.maxWidth.toFloat()
                val boxH = constraints.maxHeight.toFloat()
                val scale = min(boxW / bitmap.width, boxH / bitmap.height)
                val dw = bitmap.width * scale
                val dh = bitmap.height * scale
                val ox = (boxW - dw) / 2f
                val oy = (boxH - dh) / 2f

                fun toImage(p: Offset) = Offset(((p.x - ox) / dw).coerceIn(0f, 1f), ((p.y - oy) / dh).coerceIn(0f, 1f))

                Canvas(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(index, boxW, boxH) {
                            detectDragGestures(
                                onDragStart = {
                                    dragStart = toImage(it)
                                    dragEnd = dragStart
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    dragEnd = toImage(change.position)
                                },
                                onDragEnd = {
                                    val s = dragStart
                                    val e = dragEnd
                                    if (s != null && e != null && kotlin.math.abs(s.x - e.x) > 0.01f && kotlin.math.abs(s.y - e.y) > 0.01f) {
                                        current += RectF(min(s.x, e.x), min(s.y, e.y), max(s.x, e.x), max(s.y, e.y))
                                    }
                                    dragStart = null
                                    dragEnd = null
                                },
                                onDragCancel = {
                                    dragStart = null
                                    dragEnd = null
                                },
                            )
                        },
                ) {
                    drawImage(
                        image = bitmap,
                        dstOffset = IntOffset(ox.roundToInt(), oy.roundToInt()),
                        dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
                    )
                    current.forEach { r ->
                        drawRect(
                            Color.Black,
                            topLeft = Offset(ox + r.left * dw, oy + r.top * dh),
                            size = Size(r.width() * dw, r.height() * dh),
                        )
                    }
                    val s = dragStart
                    val e = dragEnd
                    if (s != null && e != null) {
                        val topLeft = Offset(ox + min(s.x, e.x) * dw, oy + min(s.y, e.y) * dh)
                        val size = Size(kotlin.math.abs(e.x - s.x) * dw, kotlin.math.abs(e.y - s.y) * dh)
                        drawRect(Color.Black.copy(alpha = 0.7f), topLeft = topLeft, size = size)
                        drawRect(RedactAccent, topLeft = topLeft, size = size, style = Stroke(2.dp.toPx()))
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { if (index > 0) index-- else onCancel() }) {
                    Text(stringResource(if (index > 0) R.string.back else R.string.cancel), color = Color.White)
                }
                IconButton(onClick = { if (current.isNotEmpty()) current.removeAt(current.lastIndex) }, enabled = current.isNotEmpty()) {
                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = stringResource(R.string.undo_last), tint = Color.White)
                }
                Button(
                    onClick = {
                        if (index < images.lastIndex) index++ else onDone(areas.map { it.toList() })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedactAccent, contentColor = Color.Black),
                ) {
                    Text(stringResource(if (index < images.lastIndex) R.string.next else R.string.done))
                }
            }
        }
    }
}
