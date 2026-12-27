@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package np.com.manjultamrakar.cutout.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.graphics.PointF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.RemoveCircle
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import np.com.manjultamrakar.cutout.ui.theme.DynamicWeightText
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import np.com.manjultamrakar.cutout.editor.Backdrop
import np.com.manjultamrakar.cutout.editor.EditorUi
import np.com.manjultamrakar.cutout.editor.EditorViewModel
import np.com.manjultamrakar.cutout.editor.Tool

@Composable
fun EditorScreen(vm: EditorViewModel, snackbar: SnackbarHostState, onClose: () -> Unit) {
    val ui = vm.ui
    var comparing by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        TopBar(ui, onClose = onClose, onUndo = vm::undo, onRedo = vm::redo, onShare = vm::share, onSave = vm::save)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Stage(ui, comparing, onTap = vm::tap, onStroke = vm::paint, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            StatusPill(ui, Modifier.align(Alignment.TopCenter).padding(top = 16.dp))
            Hint(ui, comparing, Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp))
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
        }
        Backgrounds(ui, onPick = vm::setBackdrop)
        Box(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 4.dp, bottom = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Tools(ui, vm, onCompare = { comparing = it })
        }
    }
}

@Composable
private fun TopBar(
    ui: EditorUi,
    onClose: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
) {
    // Close on the left, undo/redo truly centred, share/save on the right.
    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
    ) {
        IconButton(onClick = onClose, shapes = IconButtonDefaults.shapes(), modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
        // Undo and redo as a connected pair.
        Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            FilledTonalIconButton(
                onClick = onUndo,
                enabled = ui.canUndo && !ui.busy,
                shapes = IconButtonDefaults.shapes(
                    ButtonGroupDefaults.connectedLeadingButtonShape,
                    ButtonGroupDefaults.connectedLeadingButtonPressShape,
                ),
                modifier = Modifier.size(width = 52.dp, height = 44.dp),
            ) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo") }
            FilledTonalIconButton(
                onClick = onRedo,
                enabled = ui.canRedo && !ui.busy,
                shapes = IconButtonDefaults.shapes(
                    ButtonGroupDefaults.connectedTrailingButtonShape,
                    ButtonGroupDefaults.connectedTrailingButtonPressShape,
                ),
                modifier = Modifier.size(width = 52.dp, height = 44.dp),
            ) { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo") }
        }
        // Share and save as a second connected pair; save is filled as the main action.
        Row(
            Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            FilledTonalIconButton(
                onClick = onShare,
                enabled = ui.hasSubject && !ui.busy,
                shapes = IconButtonDefaults.shapes(
                    ButtonGroupDefaults.connectedLeadingButtonShape,
                    ButtonGroupDefaults.connectedLeadingButtonPressShape,
                ),
                modifier = Modifier.size(width = 52.dp, height = 44.dp),
            ) { Icon(Icons.Rounded.Share, contentDescription = "Share") }
            FilledIconButton(
                onClick = onSave,
                enabled = ui.hasSubject && !ui.busy,
                shapes = IconButtonDefaults.shapes(
                    ButtonGroupDefaults.connectedTrailingButtonShape,
                    ButtonGroupDefaults.connectedTrailingButtonPressShape,
                ),
                modifier = Modifier.size(width = 52.dp, height = 44.dp),
            ) { Icon(Icons.Rounded.Download, contentDescription = "Save to gallery") }
        }
    }
}

/** The photo, its backdrop and the cutout, with pinch-to-zoom and tap-to-select. */
@Composable
private fun Stage(
    ui: EditorUi,
    comparing: Boolean,
    onTap: (Float, Float) -> Unit,
    onStroke: (List<PointF>, Float) -> Unit,
    modifier: Modifier,
) {
    val image = ui.image ?: return
    val original = remember(image) { image.asImageBitmap() }
    val cutout = remember(ui.cutout) { ui.cutout?.asImageBitmap() }
    val blurred = remember(ui.blurred) { ui.blurred?.asImageBitmap() }
    val tap by rememberUpdatedState(onTap)
    val stroke by rememberUpdatedState(onStroke)
    val trail = remember { mutableStateListOf<Offset>() }
    // Keep the stroke on screen until the edited cutout replaces it.
    LaunchedEffect(ui.cutout) { trail.clear() }

    var scale by remember(image) { mutableFloatStateOf(1f) }
    var offset by remember(image) { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        val ratio = image.width / image.height.toFloat()
        val fitWidth = maxWidth / maxHeight > ratio
        val w = if (fitWidth) maxHeight * ratio else maxWidth
        val h = if (fitWidth) maxHeight else maxWidth / ratio
        val density = LocalDensity.current
        val wPx = with(density) { w.toPx() }
        val hPx = with(density) { h.toPx() }
        val middle = with(density) { Offset(maxWidth.toPx() / 2f, maxHeight.toPx() / 2f) }

        val zoom = rememberTransformableState { centroid: Offset, change: Float, pan: Offset, _: Float ->
            val s = (scale * change).coerceIn(1f, 6f)
            // Keep the point under the fingers still while zooming.
            val c = centroid - middle
            val next = c - (c - offset) * (s / scale) + pan
            val maxX = (s - 1f) * wPx / 2f
            val maxY = (s - 1f) * hPx / 2f
            scale = s
            offset = Offset(next.x.coerceIn(-maxX, maxX), next.y.coerceIn(-maxY, maxY))
        }

        Box(
            Modifier
                .fillMaxSize()
                .transformable(zoom),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(w, h)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .pointerInput(image, ui.brush, scale) {
                        if (!ui.brush) {
                            detectTapGestures { p -> tap(p.x / size.width, p.y / size.height) }
                        } else {
                            // The brush is a fixed size on screen, so zooming in gives finer control.
                            val radius = BrushRadius.toPx() / scale
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                trail.clear()
                                trail += down.position
                                down.consume()
                                var painted = true
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.size > 1) {
                                        // A second finger means pinch-zoom, not paint.
                                        painted = false
                                        trail.clear()
                                        break
                                    }
                                    val change = event.changes.first()
                                    if (!change.pressed) break
                                    trail += change.position
                                    change.consume()
                                }
                                if (painted && trail.isNotEmpty()) {
                                    stroke(trail.map { PointF(it.x / size.width, it.y / size.height) }, radius / size.width)
                                }
                            }
                        }
                    },
            ) {
                val fill = Modifier.matchParentSize()
                if (comparing || !ui.hasSubject || cutout == null) {
                    Image(original, null, fill, contentScale = ContentScale.FillBounds)
                } else {
                    when (val b = ui.backdrop) {
                        Backdrop.Transparent -> Checkerboard(fill)
                        Backdrop.Blur -> blurred?.let { Image(it, null, fill, contentScale = ContentScale.FillBounds) }
                        is Backdrop.Solid -> Box(fill.background(Color(b.argb)))
                    }
                    if (ui.showRemoved) Image(original, null, fill, alpha = .3f, contentScale = ContentScale.FillBounds)
                    Crossfade(cutout, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "cutout") {
                        Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                    }
                }
                if (trail.isNotEmpty()) BrushTrail(trail, keep = ui.tool == Tool.Add || !ui.hasSubject, scale, Modifier.matchParentSize())
                if (ui.busy && ui.status != null) BusyEffect(ui, Modifier.matchParentSize())
            }
        }
    }
}

private val BrushRadius = 22.dp

/** The stroke being painted, tinted by what it will do. */
@Composable
private fun BrushTrail(points: List<Offset>, keep: Boolean, scale: Float, modifier: Modifier) {
    val color = if (keep) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Canvas(modifier) {
        val width = BrushRadius.toPx() * 2 / scale
        if (points.size == 1) {
            drawCircle(color.copy(alpha = .45f), radius = width / 2, center = points[0])
        } else {
            val path = Path().apply {
                moveTo(points[0].x, points[0].y)
                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
            }
            drawPath(path, color.copy(alpha = .45f), style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** A ripple where the user tapped, or a sweeping glow while looking for the subject. */
@Composable
private fun BusyEffect(ui: EditorUi, modifier: Modifier) {
    val pulse = ui.pulse
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val ring = MaterialTheme.colorScheme.primaryContainer
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val motion = rememberInfiniteTransition(label = "busy")
    val t by motion.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(if (pulse == null) 1500 else 900, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    Box(
        modifier.drawWithContent {
            if (pulse != null) {
                val center = Offset(pulse.x * size.width, pulse.y * size.height)
                drawCircle(ring.copy(alpha = 1f - t), radius = 12.dp.toPx() + 40.dp.toPx() * t, center = center, style = Stroke(4.dp.toPx()))
                drawCircle(onPrimary, radius = 9.dp.toPx(), center = center)
                drawCircle(primary, radius = 6.dp.toPx(), center = center)
            } else {
                val band = size.width * .7f
                val x = -band + (size.width + 2 * band) * t
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, primary.copy(alpha = .35f), tertiary.copy(alpha = .35f), Color.Transparent),
                        start = Offset(x - band, 0f),
                        end = Offset(x, size.height * .4f),
                    ),
                )
            }
        },
    )
}

@Composable
private fun StatusPill(ui: EditorUi, modifier: Modifier) {
    AnimatedVisibility(
        visible = ui.busy && ui.status != null,
        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = .6f),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = .8f),
        modifier = modifier,
    ) {
        var label by remember { mutableStateOf("") }
        ui.status?.let { label = it }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shadowElevation = 6.dp,
        ) {
            Row(
                Modifier.padding(start = 6.dp, end = 18.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LoadingIndicator(Modifier.size(36.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.width(6.dp))
                val breathe by rememberInfiniteTransition(label = "label").animateFloat(
                    450f, 800f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "weight",
                )
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(fontWeight = FontWeight(breathe.toInt())),
                )
            }
        }
    }
}

@Composable
private fun Hint(ui: EditorUi, comparing: Boolean, modifier: Modifier) {
    val text = when {
        comparing -> "Original"
        !ui.hasSubject -> "Tap the subject you want to keep"
        ui.brush && ui.tool == Tool.Add -> "Restore brush  ·  paint back what to keep"
        ui.brush -> "Eraser  ·  paint over what to remove"
        ui.tool == Tool.Add -> "Keep  ·  tap anything to add it"
        else -> "Erase  ·  tap anything to remove it"
    }
    AnimatedVisibility(
        visible = !ui.busy && ui.image != null,
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = .88f),
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ) {
            DynamicWeightText(
                text,
                MaterialTheme.typography.labelLargeEmphasized,
                weight = if (ui.tool == Tool.Erase && ui.hasSubject) 800 else 600,
                from = 300,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

/** Selection tools in a vibrant floating toolbar, with Auto as its FAB. */
@Composable
private fun Tools(ui: EditorUi, vm: EditorViewModel, onCompare: (Boolean) -> Unit) {
    val finding = ui.busy && ui.status != null && ui.pulse == null
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(
                onClick = vm::auto,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                if (finding) {
                    LoadingIndicator(Modifier.size(40.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Find subject automatically")
                }
            }
        },
    ) {
        ToolToggle(ui.tool == Tool.Add, Icons.Rounded.AddCircle, Icons.Outlined.AddCircle, "Keep") { vm.setTool(Tool.Add) }
        ToolToggle(ui.tool == Tool.Erase, Icons.Rounded.RemoveCircle, Icons.Outlined.RemoveCircle, "Erase", enabled = ui.hasSubject) {
            vm.setTool(Tool.Erase)
        }
        ToolToggle(ui.brush, Icons.Rounded.Brush, Icons.Outlined.Brush, "Brush: paint instead of tap") { vm.toggleBrush() }
        ToolToggle(ui.refine, Icons.Rounded.AutoFixHigh, Icons.Outlined.AutoFixHigh, "Refine edges", enabled = !ui.busy) { vm.setRefine(!ui.refine) }
        ToolToggle(ui.showRemoved, Icons.Rounded.Visibility, Icons.Outlined.VisibilityOff, "Show removed areas", enabled = ui.hasSubject) {
            vm.toggleShowRemoved()
        }
        CompareButton(enabled = ui.hasSubject, onCompare = onCompare)
    }
}

/** No container: on shows the filled icon with a dot beneath, off the outlined one. */
@Composable
private fun ToolToggle(
    checked: Boolean,
    on: ImageVector,
    off: ImageVector,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val dot by animateFloatAsState(if (checked) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "dot")
    IconToggleButton(
        checked = checked,
        onCheckedChange = { onClick() },
        enabled = enabled,
        colors = toolToggleColors(),
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(if (checked) on else off, contentDescription = description)
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .size(5.dp)
                    .graphicsLayer {
                        scaleX = dot
                        scaleY = dot
                    }
                    .clip(CircleShape)
                    .background(LocalContentColor.current),
            )
        }
    }
}

/** On the primary-container toolbar: no container either way, just icon strength. */
@Composable
private fun toolToggleColors() = MaterialTheme.colorScheme.let { c ->
    IconButtonDefaults.iconToggleButtonColors(
        containerColor = Color.Transparent,
        contentColor = c.onPrimaryContainer.copy(alpha = .72f),
        disabledContainerColor = Color.Transparent,
        disabledContentColor = c.onPrimaryContainer.copy(alpha = .3f),
        checkedContainerColor = Color.Transparent,
        checkedContentColor = c.onPrimaryContainer,
    )
}

/** Shows the original photo for as long as it is held. */
@Composable
private fun CompareButton(enabled: Boolean, onCompare: (Boolean) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed, enabled) { onCompare(pressed && enabled) }
    IconButton(
        onClick = {},
        enabled = enabled,
        interactionSource = interaction,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            disabledContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .38f),
        ),
    ) {
        Icon(Icons.Rounded.Compare, contentDescription = "Hold to see the original")
    }
}

@Composable
private fun Backgrounds(ui: EditorUi, onPick: (Backdrop) -> Unit) {
    val photo = remember(ui.image) { ui.image?.asImageBitmap() }
    val choices = backdropChoices()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(choices) { choice ->
            Swatch(choice, photo, selected = ui.backdrop == choice, enabled = ui.hasSubject) { onPick(choice) }
        }
    }
}

/** Transparent, blurred, plain white and black, then colours from the dynamic scheme. */
@Composable
private fun backdropChoices(): List<Backdrop> {
    val c = MaterialTheme.colorScheme
    return remember(c) {
        listOf(
            Backdrop.Transparent,
            Backdrop.Blur,
            Backdrop.Solid(Color.White.toArgb()),
            Backdrop.Solid(Color(0xFF111111).toArgb()),
            Backdrop.Solid(c.surfaceContainerHighest.toArgb()),
            Backdrop.Solid(c.primaryContainer.toArgb()),
            Backdrop.Solid(c.secondaryContainer.toArgb()),
            Backdrop.Solid(c.tertiaryContainer.toArgb()),
            Backdrop.Solid(c.primary.toArgb()),
            Backdrop.Solid(c.tertiary.toArgb()),
        )
    }
}

/** A round swatch that morphs into a cookie when picked. */
@Composable
private fun Swatch(choice: Backdrop, photo: ImageBitmap?, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val progress by animateFloatAsState(
        if (selected) 1f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "swatch",
    )
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val shape = MorphShape(morph, progress)
    Box(
        Modifier
            .size(52.dp)
            .graphicsLayer {
                rotationZ = progress * 40f
                alpha = if (enabled) 1f else .45f
            }
            .clip(shape)
            .border(if (selected) 3.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val fill = Modifier.matchParentSize()
        val mark: Color
        when (choice) {
            Backdrop.Transparent -> {
                Checkerboard(fill, cell = 7.dp)
                mark = colors.onSurface
            }
            Backdrop.Blur -> {
                if (photo != null) Image(photo, null, fill.graphicsLayer { alpha = .75f }, contentScale = ContentScale.Crop)
                Box(fill.background(colors.scrim.copy(alpha = .2f)))
                mark = Color.White
            }
            is Backdrop.Solid -> {
                val c = Color(choice.argb)
                Box(fill.background(c))
                mark = if (c.luminance() > .5f) Color.Black else Color.White
            }
        }
        Box(Modifier.graphicsLayer { rotationZ = -progress * 40f }) {
            when {
                selected -> Icon(Icons.Rounded.Check, contentDescription = null, tint = mark, modifier = Modifier.size(22.dp))
                choice == Backdrop.Blur -> Icon(Icons.Rounded.BlurOn, contentDescription = "Blurred photo", tint = mark, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
fun DiscardDialog(onDiscard: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { DialogBadge() },
        title = { Text("Discard this cutout?") },
        text = { Text("Your edits haven't been saved yet.") },
        confirmButton = { Button(onClick = onDiscard, shapes = ButtonDefaults.shapes()) { Text("Discard") } },
        dismissButton = { TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Keep editing") } },
    )
}

/** A soft shape badge for the dialog, in keeping with the rest of the app. */
@Composable
private fun DialogBadge() {
    Box(
        Modifier
            .size(48.dp)
            .clip(MaterialShapes.Cookie6Sided.toShape())
            .background(MaterialTheme.colorScheme.tertiaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}
