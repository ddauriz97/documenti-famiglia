package app.familydocs.mrz

import java.io.DataInputStream
import java.io.InputStream
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Piccola rete che legge una riga di caratteri OCR-B, il carattere delle righe "<<<".
 * È addestrata da zero con righe inventate (vedi tools/mrz) e gira tutta sul telefono, senza librerie.
 */
class MrzNet(input: InputStream) {
    private class Layer(
        val kernelH: Int, val kernelW: Int, val inputs: Int, val outputs: Int,
        val strideH: Int, val strideW: Int, val padH: Int,
        /** Pesi ordinati per uscita, ingresso, riga, colonna. */
        val weights: FloatArray, val bias: FloatArray,
    )

    private val layers: List<Layer>

    init {
        DataInputStream(input.buffered()).use { data ->
            require(data.readInt() == MAGIC)
            layers = List(data.readByte().toInt()) {
                val s = IntArray(7) { data.readUnsignedByte() }
                val perOutput = s[0] * s[1] * s[2]
                val scales = FloatArray(s[3]) { data.readFloat() }
                val bias = FloatArray(s[3]) { data.readFloat() }
                val raw = ByteArray(perOutput * s[3])
                data.readFully(raw)
                Layer(s[0], s[1], s[2], s[3], s[4], s[5], s[6], FloatArray(raw.size) { raw[it] * scales[it / perOutput] }, bias)
            }
        }
    }

    /** Testo letto e fiducia media, da 0 a 1. */
    class Reading(val text: String, val confidence: Float)

    /** [strip]: riga di testo scuro su chiaro, alta [HEIGHT] pixel, con valori da 0 a 255. */
    fun read(strip: FloatArray, width: Int): Reading {
        var height = HEIGHT
        var w = width
        var x = normalize(strip)
        layers.forEachIndexed { i, layer ->
            val outH = (height + 2 * layer.padH - layer.kernelH) / layer.strideH + 1
            val outW = (w + 2 * (layer.kernelW / 2) - layer.kernelW) / layer.strideW + 1
            x = convolve(x, height, w, layer, outH, outW, rectify = i < layers.lastIndex)
            height = outH
            w = outW
        }
        return decode(x, w)
    }

    private fun normalize(strip: FloatArray): FloatArray {
        val mean = strip.average().toFloat()
        var sum = 0.0
        for (v in strip) sum += (v - mean) * (v - mean)
        val deviation = sqrt(sum / strip.size).toFloat() + 8f
        return FloatArray(strip.size) { (strip[it] - mean) / deviation }
    }

    private fun convolve(x: FloatArray, h: Int, w: Int, l: Layer, outH: Int, outW: Int, rectify: Boolean): FloatArray {
        val out = FloatArray(l.outputs * outH * outW)
        val padW = l.kernelW / 2
        for (o in 0 until l.outputs) {
            for (r in 0 until outH) {
                val start = (o * outH + r) * outW
                for (kh in 0 until l.kernelH) {
                    val row = r * l.strideH - l.padH + kh
                    if (row < 0 || row >= h) continue
                    for (c in 0 until l.inputs) {
                        val source = (c * h + row) * w
                        val at = ((o * l.inputs + c) * l.kernelH + kh) * l.kernelW
                        for (kw in 0 until l.kernelW) {
                            val weight = l.weights[at + kw]
                            val shift = kw - padW
                            val from = if (shift < 0) (-shift + l.strideW - 1) / l.strideW else 0
                            val to = minOf(outW - 1, (w - 1 - shift) / l.strideW)
                            var p = source + from * l.strideW + shift
                            for (q in start + from..start + to) {
                                out[q] += weight * x[p]
                                p += l.strideW
                            }
                        }
                    }
                }
                for (q in start until start + outW) {
                    val v = out[q] + l.bias[o]
                    out[q] = if (rectify && v < 0f) 0f else v
                }
            }
        }
        return out
    }

    /** Un carattere (o "vuoto") per colonna: si tolgono i vuoti e le ripetizioni della stessa colonna. */
    private fun decode(scores: FloatArray, columns: Int): Reading {
        val text = StringBuilder()
        var previous = BLANK
        var confidence = 0f
        var best = 0f
        for (c in 0 until columns) {
            var k = 0
            for (i in 1..BLANK) if (scores[i * columns + c] > scores[k * columns + c]) k = i
            if (k != BLANK) {
                val top = scores[k * columns + c]
                var sum = 0f
                for (i in 0..BLANK) sum += exp(scores[i * columns + c] - top)
                if (k != previous) {
                    confidence += best
                    best = 0f
                    text.append(ALPHABET[k])
                }
                best = maxOf(best, 1f / sum)
            }
            previous = k
        }
        confidence += best
        return Reading(text.toString(), if (text.isEmpty()) 0f else confidence / text.length)
    }

    companion object {
        const val HEIGHT = 24

        /** Passo dei caratteri nella striscia, in pixel. */
        const val PITCH = 16
        private const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ<"
        private const val BLANK = 37
        private const val MAGIC = 0x4D525A31
    }
}
