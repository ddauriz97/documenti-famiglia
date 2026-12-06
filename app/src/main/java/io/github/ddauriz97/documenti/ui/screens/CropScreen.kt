package io.github.ddauriz97.documenti.ui.screens

import android.graphics.Bitmap
import android.graphics.PointF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.ddauriz97.documenti.R
import androidx.compose.ui.res.stringResource
import io.github.ddauriz97.documenti.data.CropData
import io.github.ddauriz97.documenti.util.Images
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val Accent = Color(0xFF6CB8FF)
private const val INSET = 0.06f

private fun defaultCorners() = listOf(
    Offset(INSET, INSET),
    Offset(1 - INSET, INSET),
    Offset(1 - INSET, 1 - INSET),
    Offset(INSET, 1 - INSET),
)

private fun fullCorners() = listOf(Offset(0f, 0f), Offset(1f, 0f), Offset(1f, 1f), Offset(0f, 1f))

/**
 * Ritaglio del documento: quattro angoli da trascinare sui bordi.
 * Il risultato viene raddrizzato anche se la foto è storta.
 */
@Composable
fun CropScreen(
    source: Bitmap,
    onCancel: () -> Unit,
    onConfirm: (result: Bitmap, crop: CropData) -> Unit,
    initial: CropData? = null,
    title: String? = null,
) {
    // Si parte sempre dalla foto intera: rotazione e angoli dell'ultimo ritaglio, se ci sono.
    var rotation by remember { mutableIntStateOf(((initial?.rotation ?: 0) % 360 + 360) % 360) }
    var bitmap by remember { mutableStateOf(if (rotation != 0) Images.rotate(source, rotation.toFloat()) else source) }
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var corners by remember {
        mutableStateOf(
            initial?.corners?.chunked(2)?.map { (x, y) -> Offset(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f)) } ?: defaultCorners(),
        )
    }
    var active by remember { mutableIntStateOf(-1) }
    var working by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BackHandler { if (!working) onCancel() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding(),
    ) {
        if (title != null) {
            Text(
                title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp),
            )
        }
        Text(
            stringResource(R.string.crop_instructions),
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
                .padding(horizontal = 28.dp, vertical = 12.dp),
        ) {
            val boxW = constraints.maxWidth.toFloat()
            val boxH = constraints.maxHeight.toFloat()
            val scale = min(boxW / bitmap.width, boxH / bitmap.height)
            val dw = bitmap.width * scale
            val dh = bitmap.height * scale
            val ox = (boxW - dw) / 2f
            val oy = (boxH - dh) / 2f
            val touchRadius = with(density) { 48.dp.toPx() }

            fun toScreen(p: Offset) = Offset(ox + p.x * dw, oy + p.y * dh)

            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(bitmap, boxW, boxH) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                val nearest = corners.indices.minByOrNull { (toScreen(corners[it]) - pos).getDistance() }
                                active = if (nearest != null &&
                                    (toScreen(corners[nearest]) - pos).getDistance() < touchRadius
                                ) {
                                    nearest
                                } else {
                                    -1
                                }
                            },
                            onDragEnd = { active = -1 },
                            onDragCancel = { active = -1 },
                            onDrag = { change, drag ->
                                val index = active
                                if (index >= 0) {
                                    change.consume()
                                    val c = corners[index]
                                    val moved = Offset(
                                        (c.x + drag.x / dw).coerceIn(0f, 1f),
                                        (c.y + drag.y / dh).coerceIn(0f, 1f),
                                    )
                                    corners = corners.toMutableList().also { it[index] = moved }
                                }
                            },
                        )
                    },
            ) {
                drawImage(
                    image = image,
                    dstOffset = IntOffset(ox.roundToInt(), oy.roundToInt()),
                    dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
                )

                val pts = corners.map { toScreen(it) }
                val quad = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1..3) lineTo(pts[i].x, pts[i].y)
                    close()
                }
                val shade = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(ox, oy, ox + dw, oy + dh))
                    addPath(quad)
                }
                drawPath(shade, Color.Black.copy(alpha = 0.6f))
                drawPath(quad, Accent, style = Stroke(width = 2.dp.toPx()))
                pts.forEachIndexed { i, p ->
                    drawCircle(Color.White, radius = if (i == active) 14.dp.toPx() else 11.dp.toPx(), center = p)
                    drawCircle(Accent, radius = 8.dp.toPx(), center = p)
                }

                // Lente d'ingrandimento sull'angolo che si sta spostando.
                if (active >= 0) {
                    val r = 60.dp.toPx()
                    val p = pts[active]
                    val center = Offset(
                        if (p.x < size.width / 2) size.width - r - 4.dp.toPx() else r + 4.dp.toPx(),
                        r + 4.dp.toPx(),
                    )
                    val zoom = 3f
                    val half = r / (scale * zoom)
                    val src = Offset(corners[active].x * bitmap.width, corners[active].y * bitmap.height)
                    val sl = src.x - half
                    val st = src.y - half
                    val cl = max(0f, sl)
                    val ct = max(0f, st)
                    val cr = min(bitmap.width.toFloat(), src.x + half)
                    val cb = min(bitmap.height.toFloat(), src.y + half)
                    val k = r / half
                    val loupe = Path().apply { addOval(Rect(center, r)) }
                    clipPath(loupe) {
                        drawRect(Color.Black, topLeft = center - Offset(r, r), size = Size(2 * r, 2 * r))
                        val srcW = (cr - cl).toInt()
                        val srcH = (cb - ct).toInt()
                        if (srcW > 0 && srcH > 0) {
                            drawImage(
                                image = image,
                                srcOffset = IntOffset(cl.toInt(), ct.toInt()),
                                srcSize = IntSize(srcW, srcH),
                                dstOffset = IntOffset(
                                    (center.x - r + (cl - sl) * k).roundToInt(),
                                    (center.y - r + (ct - st) * k).roundToInt(),
                                ),
                                dstSize = IntSize((srcW * k).roundToInt().coerceAtLeast(1), (srcH * k).roundToInt().coerceAtLeast(1)),
                            )
                        }
                    }
                    drawCircle(Color.White, radius = r, center = center, style = Stroke(2.dp.toPx()))
                    val cross = 10.dp.toPx()
                    drawLine(Accent, center - Offset(cross, 0f), center + Offset(cross, 0f), strokeWidth = 2.dp.toPx())
                    drawLine(Accent, center - Offset(0f, cross), center + Offset(0f, cross), strokeWidth = 2.dp.toPx())
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel, enabled = !working) { Text(stringResource(R.string.cancel), color = Color.White) }
            Row {
                IconButton(onClick = {
                    bitmap = Images.rotate(bitmap, 90f)
                    rotation = (rotation + 90) % 360
                    corners = defaultCorners()
                }, enabled = !working) {
                    Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = stringResource(R.string.rotate), tint = Color.White)
                }
                IconButton(onClick = { corners = fullCorners() }, enabled = !working) {
                    Icon(Icons.Outlined.Fullscreen, contentDescription = stringResource(R.string.use_whole_photo), tint = Color.White)
                }
            }
            Button(
                onClick = {
                    working = true
                    val current = bitmap
                    val points = corners.map { PointF(it.x, it.y) }
                    scope.launch {
                        val result = withContext(Dispatchers.Default) { Images.warp(current, points) }
                        onConfirm(result, CropData(rotation, points.flatMap { listOf(it.x, it.y) }))
                    }
                },
                enabled = !working,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.Black),
            ) {
                if (working) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                } else {
                    Icon(Icons.Outlined.Check, contentDescription = null)
                }
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.done))
            }
        }
    }
}
