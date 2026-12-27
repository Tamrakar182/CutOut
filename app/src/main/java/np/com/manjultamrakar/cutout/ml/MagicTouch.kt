package np.com.manjultamrakar.cutout.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.os.SystemClock
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.ByteBufferExtractor
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.components.containers.NormalizedKeypoint
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.interactivesegmenter.InteractiveSegmenter
import com.google.mediapipe.tasks.vision.interactivesegmenter.InteractiveSegmenterOptions
import com.google.mediapipe.tasks.vision.interactivesegmenter.Stroke
import java.nio.ByteOrder
import np.com.manjultamrakar.cutout.core.MaskOps

/**
 * MediaPipe Magic Touch v2 (INT8 encoder + decoder at 768 × 768) through MediaPipe's stateful
 * InteractiveSegmenter.
 *
 * The encoder runs once per image in [use]; every [segment] call after that only runs the
 * small decoder against the cached features, so repeated taps on the same photo are cheap.
 * Runs on the CPU, which Google measures as the faster delegate for this model.
 */
class MagicTouch(context: Context) : AutoCloseable {

    private val segmenter = InteractiveSegmenter.createFromOptions(
        context,
        InteractiveSegmenterOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath(MODEL)
                    .setDelegate(Delegate.CPU)
                    .setDelegateOptions(
                        BaseOptions.DelegateOptions.CpuOptions.builder()
                            .setNumThreads(THREADS)
                            .setUseXnnpack(true)
                            .build(),
                    )
                    .build(),
            )
            .build(),
    )

    private var source: Bitmap? = null
    private var current: MPImage? = null

    /** Size of the image in use; masks from [segment] have this size. */
    var width = 0
        private set
    var height = 0
        private set

    /** Makes [image] the one to segment. A no-op if it already is, so the encoding is reused. */
    fun use(image: Bitmap) {
        if (image === source) return
        current?.close()
        // MPImage.close() recycles the bitmap it wraps, so MediaPipe gets its own copy.
        val mp = BitmapImageBuilder(image.copy(Bitmap.Config.ARGB_8888, false)).build()
        val start = SystemClock.elapsedRealtime()
        segmenter.setImage(mp)
        Log.d(TAG, "setImage ${image.width}x${image.height} ${SystemClock.elapsedRealtime() - start} ms")
        current = mp
        source = image
        width = image.width
        height = image.height
    }

    /**
     * Foreground probability (width × height, row major) for the object under the positive
     * [points], given in pixels of the image in [use].
     */
    fun segment(vararg points: PointF): FloatArray {
        val stroke = Stroke.builder()
            .setBrushMode(Stroke.BrushMode.POSITIVE)
            .setPoints(points.map { NormalizedKeypoint.create(it.x / width, it.y / height) })
            .setCompleted(true)
            .build()
        val start = SystemClock.elapsedRealtime()
        val mask = segmenter.segment(listOf(stroke))
        Log.d(TAG, "segment ${SystemClock.elapsedRealtime() - start} ms")
        try {
            val buffer = ByteBufferExtractor.extract(mask, MPImage.IMAGE_FORMAT_VEC32F1)
            val values = FloatArray(mask.width * mask.height)
            buffer.order(ByteOrder.nativeOrder()).asFloatBuffer().get(values)
            return if (mask.width == width && mask.height == height) values
            else MaskOps.resample(values, mask.width, mask.height, width, height)
        } finally {
            mask.close()
        }
    }

    override fun close() {
        current?.close()
        segmenter.close()
        current = null
        source = null
    }

    private companion object {
        const val MODEL = "segment.task"
        const val TAG = "MagicTouch"
        /** Measured on a Dimensity 9000 phone: 2 threads beat 4, 6 and 8 (the decoder is memory bound). */
        const val THREADS = 2
    }
}
