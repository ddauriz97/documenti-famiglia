package app.familydocs.mrz

import app.familydocs.cards.Luma
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Trova nella foto le righe "<<<" e le legge. Il documento può essere dritto, di lato,
 * capovolto o un po' storto: le righe si cercano dai caratteri, non dalla posizione.
 */
class MrzReader(private val net: MrzNet) {

    fun read(photo: Luma): MrzData? {
        val marks = THRESHOLDS.map { marks(photo, it) }
        // Foto dritta (o capovolta), poi girata di lato.
        for (sideways in listOf(false, true)) {
            val page = Page(photo, sideways)
            val rows = align(
                marks.flatMap { found -> rows(if (sideways) found.map { Mark(it.y, photo.width - it.x, it.h, it.w) } else found) },
            )
            for (flipped in listOf(false, true)) {
                val lines = rows.mapNotNull { line(page, it, flipped) }.toMutableList()
                val data = parse(lines, flipped)
                if (data?.isComplete == true) return data
                complete(page, lines, flipped)
                (parse(lines, flipped) ?: data)?.let { return it }
            }
        }
        return null
    }

    private val MrzData.isComplete: Boolean
        get() = number != null && birthDate != null && expiryDate != null && firstName.isNotEmpty()

    /** Una riga letta. */
    private class Line(val row: Row, val text: String, val confidence: Float)

    private fun line(page: Page, row: Row, flipped: Boolean): Line? {
        val strip = strip(page, row, flipped)
        val reading = net.read(strip, strip.size / MrzNet.HEIGHT)
        return Line(row, reading.text, reading.confidence).takeIf { reading.confidence > MIN_CONFIDENCE && reading.text.length >= 20 }
    }

    private fun parse(lines: List<Line>, flipped: Boolean): MrzData? {
        val texts = lines.sortedBy { it.row.middle }.map { it.text }
        return Mrz.parse(if (flipped) texts.reversed() else texts)
    }

    /** Cerca sopra e sotto la riga letta meglio quelle che lo sfondo disegnato ha nascosto. */
    private fun complete(page: Page, lines: MutableList<Line>, flipped: Boolean) {
        val base = lines.filter { it.confidence > SURE }.maxByOrNull { it.text.length } ?: return
        for (direction in listOf(-1, 1)) {
            var from = base
            repeat(2) {
                val pitch = base.row.pitch
                fun near(y: Float) = (y - from.row.middle) * direction in 1.3f * pitch..2.9f * pitch
                val next = lines.filter { near(it.row.middle) && it.confidence > SURE }.maxByOrNull { it.confidence }
                    ?: SPACINGS.mapNotNull { line(page, from.row.moved(direction * it * pitch), flipped) }
                        .filter { it.confidence > SURE }
                        .maxByOrNull { it.confidence }
                        ?.also { found ->
                            lines.removeAll { near(it.row.middle) }
                            lines += found
                        }
                    ?: return@repeat
                from = next
            }
        }
    }

    /** La foto, eventualmente girata di 90 gradi in senso antiorario, senza copiarla. */
    private class Page(val photo: Luma, val sideways: Boolean) {
        fun at(x: Float, y: Float): Float {
            val px = if (sideways) photo.width - y else x
            val py = if (sideways) x else y
            val fx = (px - 0.5f).coerceIn(0f, photo.width - 1.001f)
            val fy = (py - 0.5f).coerceIn(0f, photo.height - 1.001f)
            val ix = fx.toInt()
            val iy = fy.toInt()
            val ax = fx - ix
            val ay = fy - iy
            val i = iy * photo.width + ix
            fun v(k: Int) = (photo.data[k].toInt() and 0xFF).toFloat()
            val right = min(ix + 1, photo.width - 1) - ix
            val down = if (iy + 1 < photo.height) photo.width else 0
            return (v(i) * (1 - ax) + v(i + right) * ax) * (1 - ay) + (v(i + down) * (1 - ax) + v(i + down + right) * ax) * ay
        }
    }

    /** Una macchia scura grande come un carattere: centro e dimensioni. */
    private class Mark(val x: Float, val y: Float, val w: Float, val h: Float)

    /** Una riga di caratteri: y = a + b·x + c·x² (c per le pagine curve), con [pitch] pixel per carattere. */
    private class Row(val start: Float, val end: Float, val a: Float, val b: Float, val c: Float, val pitch: Float, val height: Float) {
        fun y(x: Float) = a + b * x + c * x * x
        val middle: Float get() = y((start + end) / 2)
        val length: Float get() = (end - start) / pitch
        fun moved(dy: Float) = Row(start, end, a + dy, b, c, pitch, height)
        fun spanning(from: Float, to: Float) = Row(from, to, a, b, c, pitch, height)
    }

    /** Macchie più scure di ciò che hanno intorno. */
    private fun marks(photo: Luma, threshold: Float): List<Mark> {
        val w = photo.width
        val h = photo.height
        val sums = IntArray((w + 1) * (h + 1))
        for (y in 0 until h) {
            var line = 0
            for (x in 0 until w) {
                line += photo.data[y * w + x].toInt() and 0xFF
                sums[(y + 1) * (w + 1) + x + 1] = sums[y * (w + 1) + x + 1] + line
            }
        }
        val radius = max(w, h) / 50
        val dark = BooleanArray(w * h)
        for (y in 0 until h) {
            val y0 = max(0, y - radius)
            val y1 = min(h, y + radius + 1)
            for (x in 0 until w) {
                val x0 = max(0, x - radius)
                val x1 = min(w, x + radius + 1)
                val sum = sums[y1 * (w + 1) + x1] - sums[y0 * (w + 1) + x1] - sums[y1 * (w + 1) + x0] + sums[y0 * (w + 1) + x0]
                val mean = sum / ((y1 - y0) * (x1 - x0))
                dark[y * w + x] = (photo.data[y * w + x].toInt() and 0xFF) < mean - max(10f, mean * threshold)
            }
        }
        val largest = max(w, h) / 20
        val result = mutableListOf<Mark>()
        var stack = IntArray(1024)
        for (seed in dark.indices) {
            if (!dark[seed]) continue
            dark[seed] = false
            var size = 1
            stack[0] = seed
            var left = w
            var right = 0
            var top = h
            var bottom = 0
            while (size > 0) {
                val p = stack[--size]
                val x = p % w
                val y = p / w
                left = min(left, x)
                right = max(right, x)
                top = min(top, y)
                bottom = max(bottom, y)
                for (ny in max(0, y - 1)..min(h - 1, y + 1)) for (nx in max(0, x - 1)..min(w - 1, x + 1)) {
                    val q = ny * w + nx
                    if (dark[q]) {
                        dark[q] = false
                        if (size == stack.size) stack = stack.copyOf(size * 2)
                        stack[size++] = q
                    }
                }
            }
            val mw = right - left + 1
            val mh = bottom - top + 1
            if (max(mw, mh) in 6..largest) result += Mark((left + right + 1) / 2f, (top + bottom + 1) / 2f, mw.toFloat(), mh.toFloat())
        }
        return result
    }

    /** Mette in fila le macchie vicine e simili; tiene le file lunghe, dall'alto in basso. */
    private fun rows(all: List<Mark>): List<Row> {
        val marks = all.filter { it.h >= 6 && it.w <= it.h * 1.6f }.sortedBy { it.x }
        val next = IntArray(marks.size) { -1 }
        val taken = BooleanArray(marks.size)
        for (i in marks.indices) {
            val m = marks[i]
            var best = Float.MAX_VALUE
            var j = i + 1
            while (j < marks.size && marks[j].x - m.x <= 2.6f * m.h) {
                val n = marks[j]
                val dx = n.x - m.x
                val dy = abs(n.y - m.y)
                if (!taken[j] && dx > 0.35f * m.h && dy < 0.25f * m.h + 0.3f * dx && n.h / m.h in 0.55f..1.8f) {
                    val cost = dx + 2 * dy
                    if (cost < best) {
                        best = cost
                        next[i] = j
                    }
                }
                j++
            }
            if (next[i] >= 0) taken[next[i]] = true
        }
        val pieces = marks.indices.filter { !taken[it] }.map { first ->
            generateSequence(first) { i -> next[i].takeIf { it >= 0 } }.map { marks[it] }.toList()
        }.filter { it.size >= 4 }.sortedBy { it.first().x }

        // Una macchia persa spezza la fila: si riuniscono i pezzi sulla stessa linea.
        val joined = mutableListOf<MutableList<Mark>>()
        for (piece in pieces) {
            val (_, slope) = line(piece)
            val height = piece.map { it.h }.median()
            val host = joined.filter { chain ->
                val end = chain.last()
                val dx = piece.first().x - end.x
                val (a, b) = line(chain.takeLast(12))
                val tilt = if (chain.size >= piece.size) b else slope
                val expected = if (chain.size >= 8) a + b * piece.first().x else end.y + tilt * dx
                dx > 0 && dx < 14 * height && abs(piece.first().y - expected) < 0.5f * height &&
                    chain.map { it.h }.median() / height in 0.7f..1.4f
            }.minByOrNull { piece.first().x - it.last().x }
            if (host != null) host += piece else joined += piece.toMutableList()
        }
        return joined.filter { it.size >= 12 }
            .mapNotNull(::fit)
    }

    /**
     * Toglie i doppioni trovati con soglie diverse e dà alle righe dello stesso blocco gli stessi
     * estremi: nelle righe "<<<" i caratteri sono incolonnati, così si recuperano quelli persi.
     */
    private fun align(rows: List<Row>): List<Row> {
        val kept = mutableListOf<Row>()
        for (row in rows.sortedByDescending { it.length }) {
            val x = (row.start + row.end) / 2
            if (kept.none { x in it.start..it.end && abs(it.y(x) - row.y(x)) < 0.8f * row.pitch }) kept += row
            if (kept.size == MAX_ROWS) break
        }
        return kept.map { row ->
            val x = (row.start + row.end) / 2
            val block = kept.filter {
                it.pitch / row.pitch in 0.9f..1.1f && abs(it.y(x) - row.y(x)) < 6 * row.pitch &&
                    it.start < row.end && row.start < it.end
            }
            row.spanning(block.minOf { it.start }, block.maxOf { it.end })
        }.sortedBy { it.middle }
    }

    private fun fit(chain: List<Mark>): Row? {
        val pitch = chain.zipWithNext { m, n -> n.x - m.x }.median()
        val height = chain.map { it.h }.sorted().let { it[it.size * 3 / 4] }
        if (pitch < 4 || pitch / height !in 0.6f..1.7f) return null
        var used = chain
        var curve = parabola(used)
        repeat(2) {
            used = chain.filter { abs(it.y - curve.y(it.x)) < 0.3f * height }
            if (used.size < 10) return null
            curve = parabola(used)
        }
        val start = used.first().x
        val end = used.last().x
        if ((end - start) / pitch < 18) return null
        return Row(start, end, curve.a, curve.b, curve.c, pitch, height)
    }

    private fun line(marks: List<Mark>): Pair<Float, Float> {
        val mx = marks.map { it.x }.average()
        val my = marks.map { it.y }.average()
        val sxx = marks.sumOf { (it.x - mx) * (it.x - mx) }
        val b = if (sxx > 0) marks.sumOf { (it.x - mx) * (it.y - my) } / sxx else 0.0
        return (my - b * mx).toFloat() to b.toFloat()
    }

    /** Minimi quadrati di secondo grado, con le x centrate per non perdere precisione. */
    private fun parabola(marks: List<Mark>): Row {
        val mx = marks.map { it.x }.average()
        val scale = max(1.0, marks.maxOf { abs(it.x - mx) })
        val m = Array(3) { DoubleArray(4) }
        for (k in marks) {
            val t = (k.x - mx) / scale
            val powers = doubleArrayOf(1.0, t, t * t)
            for (i in 0..2) {
                for (j in 0..2) m[i][j] += powers[i] * powers[j]
                m[i][3] += powers[i] * k.y
            }
        }
        m[2][2] += 0.02 * marks.size
        for (i in 0..2) {
            for (r in 0..2) {
                if (r == i || m[i][i] == 0.0) continue
                val f = m[r][i] / m[i][i]
                for (j in i..3) m[r][j] -= f * m[i][j]
            }
        }
        val (p, q, r) = List(3) { if (m[it][it] == 0.0) 0.0 else m[it][3] / m[it][it] }
        val c = r / (scale * scale)
        val b = q / scale - 2 * c * mx
        val a = p - q / scale * mx + c * mx * mx
        return Row(0f, 0f, a.toFloat(), b.toFloat(), c.toFloat(), 0f, 0f)
    }

    /** Raddrizza una riga in una striscia alta [MrzNet.HEIGHT] con il passo che la rete si aspetta. */
    private fun strip(page: Page, row: Row, flipped: Boolean): FloatArray {
        val slope = row.b + 2 * row.c * (row.start + row.end) / 2
        val along = hypot(1f, slope)
        val step = row.pitch * along / MrzNet.PITCH
        val margin = 2.5f * row.pitch
        val from = row.start - margin
        val length = (row.end - row.start + 2 * margin) * along
        val width = (length / step).roundToInt()
        val samples = (step * 1.2f).roundToInt().coerceIn(1, 4)
        val out = FloatArray(width * MrzNet.HEIGHT)
        for (c in 0 until width) for (r in 0 until MrzNet.HEIGHT) {
            var sum = 0f
            for (i in 0 until samples) for (j in 0 until samples) {
                val u = (c + (i + 0.5f) / samples) * step / along
                val v = (r + (j + 0.5f) / samples - MrzNet.HEIGHT / 2f) * step
                val x = from + u
                val tilt = row.b + 2 * row.c * x
                val norm = hypot(1f, tilt)
                sum += page.at(x - v * tilt / norm, row.y(x) + v / norm)
            }
            val at = if (flipped) (MrzNet.HEIGHT - 1 - r) * width + (width - 1 - c) else r * width + c
            out[at] = sum / (samples * samples)
        }
        return out
    }

    private fun List<Float>.median(): Float = sorted()[size / 2]

    private companion object {
        /** Quanto un carattere è più scuro dello sfondo: molto (sfondo disegnato), poco (riflessi). */
        val THRESHOLDS = listOf(0.3f, 0.2f, 0.12f)
        const val MAX_ROWS = 8

        /** Distanze possibili tra due righe, in caratteri. */
        val SPACINGS = listOf(1.6f, 1.85f, 2.1f, 2.35f, 2.6f)
        const val SURE = 0.9f
        const val MIN_CONFIDENCE = 0.6f
    }
}
