package np.com.manjultamrakar.cutout.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.app.Application
import android.graphics.Bitmap
import android.graphics.PointF
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import np.com.manjultamrakar.cutout.core.MaskOps
import np.com.manjultamrakar.cutout.ml.Segmenter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tool { Add, Erase }

sealed interface Backdrop {
    data object Transparent : Backdrop
    data object Blur : Backdrop
    data class Solid(val argb: Int) : Backdrop
}

data class EditorUi(
    val image: Bitmap? = null,
    val cutout: Bitmap? = null,
    val blurred: Bitmap? = null,
    val backdrop: Backdrop = Backdrop.Transparent,
    val tool: Tool = Tool.Add,
    /** Paint by hand instead of tapping to select whole objects. */
    val brush: Boolean = false,
    val refine: Boolean = true,
    val showRemoved: Boolean = false,
    val opening: Boolean = false,
    val busy: Boolean = false,
    /** What the app is doing, shown while [busy]; null for quick work. */
    val status: String? = null,
    /** Normalized point of the tap being processed. */
    val pulse: PointF? = null,
    val hasSubject: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    /** Edited since the last save or share. */
    val dirty: Boolean = false,
)

sealed interface EditorEvent {
    data class Message(val text: String, val offerShare: Boolean = false) : EditorEvent
    data class Share(val uri: Uri, val mime: String) : EditorEvent
}

class EditorViewModel(private val app: Application) : AndroidViewModel(app) {

    private val segmenter = Segmenter(app)

    /** All model and mask work runs here, one job at a time. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val engine = Dispatchers.Default.limitedParallelism(1)

    var ui by mutableStateOf(EditorUi())
        private set

    private val eventChannel = Channel<EditorEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    private var doc: Document? = null
    private var job: Job? = null

    init {
        viewModelScope.launch(engine) {
            runCatching { segmenter.warmUp() }.onFailure { Log.w(TAG, "Warm-up failed", it) }
        }
    }

    fun open(uri: Uri) {
        job?.cancel()
        doc = null
        ui = EditorUi(refine = ui.refine, opening = true)
        job = viewModelScope.launch {
            val image = try {
                withContext(Dispatchers.IO) { ImageIO.decode(app, uri) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Decode failed", e)
                ui = ui.copy(opening = false)
                say("That image couldn't be opened")
                return@launch
            }
            val d = Document(image)
            doc = d
            ui = EditorUi(image = image, refine = ui.refine)
            findSubject(d, firstRun = true)
        }
    }

    fun close() {
        job?.cancel()
        doc = null
        ui = EditorUi(refine = ui.refine)
    }

    fun auto() {
        val d = doc ?: return
        if (!ui.busy) findSubject(d, firstRun = false)
    }

    private fun findSubject(d: Document, firstRun: Boolean) = work(d, "Finding the subject…") {
        val refine = ui.refine
        val cutout = withContext(engine) {
            val mask = segmenter.autoSubject(d.image) ?: return@withContext null
            d.checkpoint()
            d.replace(mask)
            d.render(refine)
        }
        if (cutout == null) {
            say(if (firstRun) "Tap the subject you want to keep" else "No clear subject found. Tap what you want to keep.")
        } else {
            publish(d, cutout)
        }
    }

    fun tap(x: Float, y: Float) {
        val d = doc ?: return
        if (ui.busy) return
        val tool = if (ui.hasSubject) ui.tool else Tool.Add
        val refine = ui.refine
        work(d, if (tool == Tool.Add) "Adding…" else "Erasing…", PointF(x, y)) {
            val cutout = withContext(engine) {
                val mask = segmenter.select(d.image, PointF(x * d.width, y * d.height))
                if (MaskOps.count(mask) == 0) return@withContext null
                d.checkpoint()
                if (tool == Tool.Add) d.add(mask) else d.erase(mask)
                d.render(refine)
            }
            if (cutout == null) say("Nothing to pick out there. Try the middle of the object.")
            else publish(d, cutout)
        }
    }

    /**
     * Applies a brush stroke. [points] are normalized to the image, [radius] is a fraction of
     * its width. Keep restores the photo under the stroke; Erase removes it.
     */
    fun paint(points: List<PointF>, radius: Float) {
        val d = doc ?: return
        if (ui.busy || points.isEmpty()) return
        val keep = ui.tool == Tool.Add || !ui.hasSubject
        val refine = ui.refine
        work(d, null) {
            publish(
                d,
                withContext(engine) {
                    d.checkpoint()
                    d.paint(points.map { PointF(it.x * d.width, it.y * d.height) }, radius * d.width, keep)
                    d.render(refine)
                },
            )
        }
    }

    fun toggleBrush() {
        ui = ui.copy(brush = !ui.brush)
    }

    fun undo() = history { it.undo() }

    fun redo() = history { it.redo() }

    private fun history(step: (Document) -> Unit) {
        val d = doc ?: return
        if (ui.busy) return
        val refine = ui.refine
        work(d, null) {
            publish(d, withContext(engine) { step(d); d.render(refine) })
        }
    }

    fun setTool(tool: Tool) {
        ui = ui.copy(tool = tool)
    }

    fun toggleShowRemoved() {
        ui = ui.copy(showRemoved = !ui.showRemoved)
    }

    fun setRefine(refine: Boolean) {
        val d = doc ?: return
        if (ui.busy || refine == ui.refine) return
        ui = ui.copy(refine = refine)
        if (!d.hasSubject) return
        work(d, if (refine) "Refining edges…" else null) {
            publish(d, withContext(engine) { d.render(refine) })
        }
    }

    fun setBackdrop(backdrop: Backdrop) {
        val d = doc ?: return
        if (backdrop == ui.backdrop) return
        if (backdrop == Backdrop.Blur && ui.blurred == null) {
            if (ui.busy) return
            work(d, null) {
                val blurred = withContext(engine) { ImageIO.blur(d.image) }
                ui = ui.copy(blurred = blurred, backdrop = backdrop, dirty = ui.dirty || ui.hasSubject)
            }
        } else {
            ui = ui.copy(backdrop = backdrop, dirty = ui.dirty || ui.hasSubject)
        }
    }

    fun save() = export("Saving…") { bitmap, png ->
        ImageIO.saveToGallery(app, bitmap, png)
        say("Saved to Pictures/${ImageIO.ALBUM}", offerShare = true)
    }

    fun share() = export("Preparing to share…") { bitmap, png ->
        val uri = ImageIO.shareable(app, bitmap, png)
        eventChannel.send(EditorEvent.Share(uri, if (png) "image/png" else "image/jpeg"))
    }

    private fun export(label: String, deliver: suspend (Bitmap, Boolean) -> Unit) {
        val d = doc ?: return
        if (ui.busy) return
        val cutout = ui.cutout
        if (cutout == null || !ui.hasSubject) {
            viewModelScope.launch { say("Select something to keep first") }
            return
        }
        val backdrop = ui.backdrop
        val blurred = ui.blurred
        work(d, label) {
            val png = backdrop == Backdrop.Transparent
            withContext(Dispatchers.IO) { deliver(ImageIO.compose(cutout, backdrop, blurred), png) }
            ui = ui.copy(dirty = false)
        }
    }

    private fun publish(d: Document, cutout: Bitmap) {
        if (doc !== d) return
        ui = ui.copy(
            cutout = cutout,
            hasSubject = d.hasSubject,
            canUndo = d.canUndo,
            canRedo = d.canRedo,
            dirty = true,
        )
    }

    /** Runs [block] as the single active job, with a busy indicator while it lasts. */
    private fun work(d: Document, status: String?, pulse: PointF? = null, block: suspend () -> Unit) {
        ui = ui.copy(busy = true, status = status, pulse = pulse)
        job = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Edit failed", e)
                say("Something went wrong: ${e.message ?: e.javaClass.simpleName}")
            } catch (e: OutOfMemoryError) {
                Log.e(TAG, "Out of memory", e)
                say("This photo is too large for this device")
            } finally {
                if (doc === d) ui = ui.copy(busy = false, status = null, pulse = null)
            }
        }
    }

    private suspend fun say(text: String, offerShare: Boolean = false) {
        eventChannel.send(EditorEvent.Message(text, offerShare))
    }

    override fun onCleared() {
        // viewModelScope is already cancelled; release the models on the engine thread.
        CoroutineScope(engine).launch { segmenter.close() }
    }

    private companion object {
        const val TAG = "Cutout"
    }
}
