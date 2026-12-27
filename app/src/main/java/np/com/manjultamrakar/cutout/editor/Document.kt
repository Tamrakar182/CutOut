package np.com.manjultamrakar.cutout.editor

import android.graphics.Bitmap
import android.graphics.PointF
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import np.com.manjultamrakar.cutout.core.MaskOps

/**
 * One photo being cut out: its pixels, the selection mask and undo history.
 * Confined to the editor's engine thread.
 */
class Document(val image: Bitmap) {
    val width = image.width
    val height = image.height
    private val size = width * height
    private val pixels = IntArray(size).also { image.getPixels(it, 0, width, 0, 0, width, height) }

    /** Luminance in 0..1, the guide image for edge refinement. */
    private val guide: FloatArray by lazy {
        FloatArray(size) { i ->
            val c = pixels[i]
            (.299f * ((c shr 16) and 255) + .587f * ((c shr 8) and 255) + .114f * (c and 255)) / 255f
        }
    }

    /** Selection strength 0..255 per pixel, stored compactly so history stays affordable. */
    private var mask = ByteArray(size)
    private val undo = ArrayDeque<ByteArray>()
    private val redo = ArrayDeque<ByteArray>()

    var hasSubject = false
        private set
    val canUndo get() = undo.isNotEmpty()
    val canRedo get() = redo.isNotEmpty()

    /** Call before every change so it can be undone. */
    fun checkpoint() {
        undo.addLast(mask.copyOf())
        if (undo.size > HISTORY) undo.removeFirst()
        redo.clear()
    }

    fun undo() {
        val previous = undo.removeLastOrNull() ?: return
        redo.addLast(mask)
        mask = previous
        update()
    }

    fun redo() {
        val next = redo.removeLastOrNull() ?: return
        undo.addLast(mask)
        mask = next
        update()
    }

    fun replace(probability: FloatArray) {
        for (i in 0 until size) mask[i] = level(probability[i]).toByte()
        update()
    }

    fun add(probability: FloatArray) {
        for (i in 0 until size) mask[i] = max(mask[i].toInt() and 255, level(probability[i])).toByte()
        update()
    }

    fun erase(probability: FloatArray) {
        for (i in 0 until size) mask[i] = min(mask[i].toInt() and 255, 255 - level(probability[i])).toByte()
        update()
    }

    /**
     * Paints a soft round brush along [points] (image pixels): restores the photo when [keep],
     * otherwise erases it. Strokes are idempotent, so overlapping stamps don't build up.
     */
    fun paint(points: List<PointF>, radius: Float, keep: Boolean) {
        if (points.isEmpty()) return
        val r = max(1f, radius)
        val hard = r * .55f
        val step = max(1f, r * .25f)
        val stamps = ArrayList<PointF>(points.size * 2)
        stamps += points[0]
        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            val n = ceil(hypot(b.x - a.x, b.y - a.y) / step).toInt()
            for (k in 1..n) stamps += PointF(a.x + (b.x - a.x) * k / n, a.y + (b.y - a.y) * k / n)
        }
        for (s in stamps) {
            val x0 = max(0, (s.x - r).toInt())
            val x1 = min(width - 1, (s.x + r).toInt() + 1)
            val y0 = max(0, (s.y - r).toInt())
            val y1 = min(height - 1, (s.y + r).toInt() + 1)
            for (y in y0..y1) {
                val dy = y - s.y
                val row = y * width
                for (x in x0..x1) {
                    val dx = x - s.x
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist >= r) continue
                    val t = if (dist <= hard) 1f else 1f - (dist - hard) / (r - hard)
                    val v = (t * t * (3 - 2 * t) * 255f + .5f).toInt()
                    val i = row + x
                    val cur = mask[i].toInt() and 255
                    mask[i] = (if (keep) max(cur, v) else min(cur, 255 - v)).toByte()
                }
            }
        }
        update()
    }

    /** The photo with its background made transparent. */
    fun render(refine: Boolean): Bitmap {
        var alpha = FloatArray(size) { (mask[it].toInt() and 255) / 255f }
        if (refine && hasSubject) {
            val side = max(width, height)
            alpha = MaskOps.tighten(
                MaskOps.guidedFilter(
                    guide, alpha, width, height,
                    radius = max(3, side / 128),
                    eps = 1.5e-3f,
                    subsample = max(1, side / 640),
                ),
            )
        }
        val out = IntArray(size)
        for (i in 0 until size) {
            val c = pixels[i]
            val a = (alpha[i] * (c ushr 24) + .5f).toInt()
            out[i] = (a shl 24) or (c and 0xFFFFFF)
        }
        return Bitmap.createBitmap(out, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun update() {
        hasSubject = mask.any { (it.toInt() and 255) > 127 }
    }

    private fun level(p: Float) = (p.coerceIn(0f, 1f) * 255f + .5f).toInt()

    private companion object {
        const val HISTORY = 12
    }
}
