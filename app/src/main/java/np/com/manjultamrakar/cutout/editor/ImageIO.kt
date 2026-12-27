package np.com.manjultamrakar.cutout.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import np.com.manjultamrakar.cutout.core.MaskOps

object ImageIO {
    /** Longest side we edit at. Larger photos are scaled down to keep memory in check. */
    const val MAX_SIDE = 1920
    const val ALBUM = "Cutout"

    fun decode(context: Context, uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width
            val h = info.size.height
            val ratio = minOf(1f, MAX_SIDE.toFloat() / max(w, h))
            decoder.setTargetSize(max(1, (w * ratio).roundToInt()), max(1, (h * ratio).roundToInt()))
        }
        return if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap
        else bitmap.copy(Bitmap.Config.ARGB_8888, false).also { bitmap.recycle() }
    }

    /** A soft, heavily blurred copy of [image], small enough to scale up when drawn. */
    fun blur(image: Bitmap): Bitmap {
        val scale = 160f / max(image.width, image.height)
        val w = max(1, (image.width * scale).roundToInt())
        val h = max(1, (image.height * scale).roundToInt())
        val small = Bitmap.createScaledBitmap(image, w, h, true)
        val px = IntArray(w * h).also { small.getPixels(it, 0, w, 0, 0, w, h) }
        if (small !== image) small.recycle()
        val channels = Array(3) { c -> FloatArray(w * h) { ((px[it] shr (16 - 8 * c)) and 255).toFloat() } }
        for (c in 0..2) repeat(3) { channels[c] = MaskOps.boxFilter(channels[c], w, h, 4) }
        for (i in px.indices) {
            px[i] = (0xFF shl 24) or
                (channels[0][i].toInt().coerceIn(0, 255) shl 16) or
                (channels[1][i].toInt().coerceIn(0, 255) shl 8) or
                channels[2][i].toInt().coerceIn(0, 255)
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Flattens the cutout over the chosen backdrop; transparent stays transparent. */
    fun compose(cutout: Bitmap, backdrop: Backdrop, blurred: Bitmap?): Bitmap {
        if (backdrop == Backdrop.Transparent) return cutout
        val out = Bitmap.createBitmap(cutout.width, cutout.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        when (backdrop) {
            is Backdrop.Solid -> canvas.drawColor(backdrop.argb)
            Backdrop.Blur -> if (blurred != null) {
                canvas.drawBitmap(blurred, null, Rect(0, 0, out.width, out.height), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            Backdrop.Transparent -> Unit
        }
        canvas.drawBitmap(cutout, 0f, 0f, null)
        return out
    }

    private fun fileName(png: Boolean): String =
        "Cutout_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + if (png) ".png" else ".jpg"

    private fun Bitmap.write(stream: java.io.OutputStream, png: Boolean) {
        val ok = if (png) compress(Bitmap.CompressFormat.PNG, 100, stream)
        else compress(Bitmap.CompressFormat.JPEG, 95, stream)
        if (!ok) throw IOException("Could not encode image")
    }

    /** Saves into Pictures/Cutout. Needs no storage permission on Android 10+. */
    fun saveToGallery(context: Context, bitmap: Bitmap, png: Boolean): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName(png))
            put(MediaStore.Images.Media.MIME_TYPE, if (png) "image/png" else "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + ALBUM)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
            ?: throw IOException("Gallery unavailable")
        try {
            resolver.openOutputStream(uri)?.use { bitmap.write(it, png) } ?: throw IOException("Gallery unavailable")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    /** Writes a temporary copy other apps can read through our FileProvider. */
    fun shareable(context: Context, bitmap: Bitmap, png: Boolean): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, fileName(png))
        file.outputStream().use { bitmap.write(it, png) }
        return FileProvider.getUriForFile(context, authority(context), file)
    }

    /** A fresh target for the camera app to write a photo into. */
    fun cameraTarget(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        return FileProvider.getUriForFile(context, authority(context), File(dir, "capture_${System.currentTimeMillis()}.jpg"))
    }

    private fun authority(context: Context) = context.packageName + ".files"
}
