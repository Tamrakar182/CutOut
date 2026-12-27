package np.com.manjultamrakar.cutout.ml

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import np.com.manjultamrakar.cutout.core.MaskOps
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SegmenterTest {
    private val w = 640
    private val h = 384
    private lateinit var frame: Bitmap
    private lateinit var segmenter: Segmenter
    private val circle = 192 * w + 160
    private val square = 192 * w + 480

    @Before fun setUp() {
        segmenter = Segmenter(InstrumentationRegistry.getInstrumentation().targetContext)
        frame = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.RED
        canvas.drawCircle(160f, 192f, 110f, paint)
        paint.color = Color.BLUE
        canvas.drawRect(380f, 92f, 580f, 292f, paint)
    }

    @After fun tearDown() {
        segmenter.close()
        frame.recycle()
    }

    @Test fun selectFollowsTheTap() {
        val left = segmenter.select(frame, PointF(160f, 192f))
        assertEquals(w * h, left.size)
        assertTrue("missing circle", left[circle] > .5f)
        assertTrue("unexpected square", left[square] < .5f)

        val right = segmenter.select(frame, PointF(480f, 192f))
        assertTrue("missing square", right[square] > .5f)
        assertTrue("unexpected circle", right[circle] < .5f)
    }

    @Test fun selectionHugsTheShape() {
        val mask = segmenter.select(frame, PointF(480f, 192f))
        val box = MaskOps.bounds(mask, w, h)
        assertNotNull(box)
        assertTrue("box $box", MaskOps.boxIou(box!!, np.com.manjultamrakar.cutout.core.Box(380, 92, 580, 292)) > .85f)
    }

    @Test fun autoSubjectFindsSomething() {
        val mask = segmenter.autoSubject(frame)
        assertFalse("detection must not recycle the photo", frame.isRecycled)
        assertNotNull(mask)
        assertTrue(MaskOps.count(mask!!) > 0)
    }
}
