package np.com.manjultamrakar.cutout.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import androidx.core.graphics.scale

/** A detected object, in image pixels. */
data class Subject(val box: RectF, val score: Float)

/** EfficientDet-Lite2 (FP16) via MediaPipe, used to find the main subject(s) automatically. */
class SubjectDetector(context: Context) : AutoCloseable {

    private val detector = ObjectDetector.createFromOptions(
        context,
        ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("detect.tflite").setDelegate(Delegate.CPU).build())
            .setMaxResults(6)
            .setScoreThreshold(.3f)
            .build(),
    )

    fun detect(image: Bitmap): List<Subject> {
        // MPImage.close() recycles the bitmap it wraps, so always hand MediaPipe its own copy.
        // The detector runs at 448 px anyway, so a smaller copy is also faster.
        val scale = minOf(1f, MAX_SIDE / maxOf(image.width, image.height).toFloat())
        val copy = if (scale < 1f) {
            image.scale(
                (image.width * scale).toInt().coerceAtLeast(1),
                (image.height * scale).toInt().coerceAtLeast(1)
            )
        } else {
            image.copy(Bitmap.Config.ARGB_8888, false)
        }
        val sx = image.width / copy.width.toFloat()
        val sy = image.height / copy.height.toFloat()
        val mp = BitmapImageBuilder(copy).build()
        return mp.use { mp ->
            detector.detect(mp).detections().map { d ->
                val b = d.boundingBox()
                Subject(RectF(b.left * sx, b.top * sy, b.right * sx, b.bottom * sy), d.categories().maxOfOrNull { it.score() } ?: 0f)
            }
        }
    }

    private companion object {
        const val MAX_SIDE = 640f
    }

    override fun close() = detector.close()
}
