package np.com.manjultamrakar.cutout.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import np.com.manjultamrakar.cutout.core.Box
import np.com.manjultamrakar.cutout.core.MaskOps

/**
 * Turns taps into masks. Not thread safe: call from one thread (the editor's engine dispatcher).
 */
class Segmenter(private val context: Context) : AutoCloseable {

    private var magic: MagicTouch? = null
    private var detector: SubjectDetector? = null
    private var detectorFailed = false

    // Two instances: one keeps the whole photo encoded for every tap, the other takes close-ups,
    // so a close-up never throws away the photo's cached encoding.
    private var close: MagicTouch? = null

    private fun magic() = magic ?: MagicTouch(context).also { magic = it }
    private fun closeUp() = close ?: MagicTouch(context).also { close = it }

    /** Loads the segmentation model ahead of the first tap. */
    fun warmUp() {
        magic()
    }

    /** Full-frame foreground probability for [point], reusing the photo's encoding. */
    private fun overview(image: Bitmap, point: PointF): FloatArray {
        val m = magic()
        m.use(image)
        return m.segment(point)
    }

    /**
     * Foreground probability at image resolution for the object under [point] (image pixels).
     *
     * A first pass over the whole frame finds the object; when it is small, a second pass on a
     * crop around it recovers detail lost at the model's 768 px input.
     */
    fun select(image: Bitmap, point: PointF): FloatArray {
        val w = image.width
        val h = image.height
        val start = SystemClock.elapsedRealtime()
        val coarse = overview(image, point)
        Log.d(TAG, "overview ${SystemClock.elapsedRealtime() - start} ms")
        val box = MaskOps.bounds(coarse, w, h) ?: return coarse
        if (box.area > SMALL * w * h) return coarse

        val pad = (max(box.width, box.height) * .2f).toInt() + 8
        val region = Rect(max(0, box.left - pad), max(0, box.top - pad), min(w, box.right + pad), min(h, box.bottom + pad))
        if (region.width() < 24 || region.height() < 24) return coarse
        if (!region.contains(point.x.toInt(), point.y.toInt())) return coarse

        val rw = region.width()
        val rh = region.height()
        val closeStart = SystemClock.elapsedRealtime()
        val crop = Bitmap.createBitmap(image, region.left, region.top, rw, rh)
        val fine = closeUp().run {
            use(crop)
            segment(PointF(point.x - region.left, point.y - region.top))
        }
        Log.d(TAG, "close-up ${SystemClock.elapsedRealtime() - closeStart} ms")

        // If the close-up disagrees badly with the overview, the crop changed what the
        // point lands on; trust the overview.
        val inCoarse = FloatArray(rw * rh)
        for (y in 0 until rh) System.arraycopy(coarse, (region.top + y) * w + region.left, inCoarse, y * rw, rw)
        if (MaskOps.iou(inCoarse, fine) < .5f) return coarse

        val out = FloatArray(w * h)
        for (y in 0 until rh) System.arraycopy(fine, y * rw, out, (region.top + y) * w + region.left, rw)
        return out
    }

    /**
     * Finds the main subject(s) without a tap. Returns null when nothing usable is found.
     */
    fun autoSubject(image: Bitmap): FloatArray? {
        val w = image.width
        val h = image.height
        val start = SystemClock.elapsedRealtime()
        val subjects = detect(image)
            .filter { it.box.width() * it.box.height() > .02f * w * h }
            .sortedByDescending { prominence(it, w, h) }
        Log.d(TAG, "detect ${SystemClock.elapsedRealtime() - start} ms, ${subjects.size} subjects")

        if (subjects.isEmpty()) {
            val center = select(image, PointF(w / 2f, h / 2f))
            val box = MaskOps.bounds(center, w, h) ?: return null
            // A mask that hugs the whole frame is the background, not a subject.
            return if (box.area > .9f * w * h || MaskOps.count(center) < .01f * w * h) null else center
        }

        val lead = prominence(subjects.first(), w, h)
        val keep = subjects.take(3).filterIndexed { i, s -> i == 0 || (s.score >= .5f && prominence(s, w, h) > .35f * lead) }
        var union: FloatArray? = null
        for (subject in keep) {
            val point = bestPoint(image, subject)
            val mask = select(image, point)
            if (MaskOps.count(mask) == 0) continue
            union = union?.also { u -> for (i in u.indices) u[i] = max(u[i], mask[i]) } ?: mask
        }
        return union
    }

    /** Larger, more confident and more central detections win. */
    private fun prominence(s: Subject, w: Int, h: Int): Float {
        val area = s.box.width() * s.box.height() / (w.toFloat() * h)
        val dx = s.box.centerX() / w - .5f
        val dy = s.box.centerY() / h - .5f
        val central = 1f - min(1f, sqrt(dx * dx + dy * dy) * 1.2f)
        return s.score * sqrt(area) * (.6f + .4f * central)
    }

    /**
     * The middle of a detection box often lands on background (between legs, through a
     * handle). Try a few points and keep the one whose mask best fills the box.
     */
    private fun bestPoint(image: Bitmap, subject: Subject): PointF {
        val b = subject.box
        val candidates = listOf(
            PointF(b.centerX(), b.centerY()),
            PointF(b.centerX(), b.top + b.height() * .3f),
            PointF(b.centerX(), b.top + b.height() * .7f),
        )
        val target = Box(b.left.toInt(), b.top.toInt(), b.right.toInt() + 1, b.bottom.toInt() + 1)
        var best = candidates.first()
        var bestScore = -1f
        for (p in candidates) {
            val mask = overview(image, p)
            val box = MaskOps.bounds(mask, image.width, image.height) ?: continue
            val score = MaskOps.boxIou(box, target)
            if (score > bestScore + .02f) {
                best = p
                bestScore = score
            }
            if (score > .85f) break
        }
        return best
    }

    private fun detect(image: Bitmap): List<Subject> {
        if (detectorFailed) return emptyList()
        return try {
            (detector ?: SubjectDetector(context).also { detector = it }).detect(image)
        } catch (e: Exception) {
            disableDetector(e)
        } catch (e: LinkageError) {
            disableDetector(e)
        }
    }

    private fun disableDetector(e: Throwable): List<Subject> {
        Log.w(TAG, "Subject detection unavailable; falling back to the frame centre", e)
        detectorFailed = true
        return emptyList()
    }

    override fun close() {
        magic?.close()
        close?.close()
        detector?.close()
        magic = null
        close = null
        detector = null
    }

    private companion object {
        /** Subjects covering less than this share of the frame get a close-up pass. */
        const val SMALL = .25f
        const val TAG = "Segmenter"
    }
}
