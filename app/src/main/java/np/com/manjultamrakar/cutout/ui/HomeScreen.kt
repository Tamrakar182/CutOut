@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package np.com.manjultamrakar.cutout.ui

import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import np.com.manjultamrakar.cutout.R
import np.com.manjultamrakar.cutout.ui.theme.DynamicWeightText

@Composable
fun HomeScreen(opening: Boolean, onPick: () -> Unit, onCamera: () -> Unit) {
    val enter = remember { Animatable(0f) }
    val spring = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(Unit) { enter.animateTo(1f, spring) }
    val showcase = Modifier.graphicsLayer {
        val p = enter.value
        scaleX = .9f + .1f * p
        scaleY = .9f + .1f * p
        alpha = p.coerceIn(0f, 1f)
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        if (maxWidth > maxHeight) {
            // Landscape and unfolded: demo on one side, words and actions on the other.
            Row(Modifier.fillMaxSize().padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Showcase(showcase.weight(1f).fillMaxHeight())
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Copy(enter)
                    Actions(opening, onPick, onCamera)
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                // The photo card takes whatever height the words and buttons leave, sized close
                // to the photo's own shape and centred in that space.
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val height = minOf(maxHeight, maxWidth * 1.045f)
                    Showcase(showcase.size(width = maxWidth, height = height))
                }
                Spacer(Modifier.height(16.dp))
                Copy(enter)
                Actions(opening, onPick, onCamera)
            }
        }
    }
}

@Composable
private fun Copy(enter: Animatable<Float, *>) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .graphicsLayer { translationY = (1 - enter.value) * 60f },
    ) {
        DynamicWeightText(
            "Cut out anything\nin one tap",
            MaterialTheme.typography.displaySmallEmphasized,
            weight = 760,
            from = 200,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "The subject is found for you. Tap to keep or erase anything else, then save a transparent PNG.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun Actions(opening: Boolean, onPick: () -> Unit, onCamera: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .height(76.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Stays enabled while a photo opens so it keeps its colour behind the indicator.
        Button(
            onClick = { if (!opening) onPick() },
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            if (opening) {
                LoadingIndicator(Modifier.size(48.dp), color = colors.onPrimary)
            } else {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text("Choose a photo", style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1)
            }
        }
        FilledTonalIconButton(
            onClick = { if (!opening) onCamera() },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(76.dp),
        ) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = "Take a photo", modifier = Modifier.size(28.dp))
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text("Everything happens on your phone", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    }
}

/**
 * A live before/after of a real cutout: the original photo on the left of the handle, the
 * cut-out subject over transparency on the right.
 */
@Composable
private fun Showcase(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    // The divider rests in the middle; drag anywhere on the card to compare, or tap to jump.
    val reveal = remember { Animatable(.5f) }
    var dragging by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val knobScale by animateFloatAsState(if (dragging) 1.18f else 1f, motion.fastSpatialSpec(), label = "knob")
    val knob = MaterialShapes.Cookie6Sided.toShape()
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(40.dp))
            .background(colors.surfaceContainerHigh)
            .pointerInput(Unit) {
                detectTapGestures { at ->
                    scope.launch { reveal.animateTo((at.x / size.width).coerceIn(0f, 1f), motion.defaultSpatialSpec()) }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { at ->
                        dragging = true
                        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        scope.launch { reveal.snapTo((at.x / size.width).coerceIn(0f, 1f)) }
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    scope.launch { reveal.snapTo((change.position.x / size.width).coerceIn(0f, 1f)) }
                }
            },
    ) {
        val wPx = with(LocalDensity.current) { maxWidth.toPx() }

        // After: the cutout over transparency.
        Checkerboard(Modifier.matchParentSize(), cell = 14.dp)
        Image(
            painterResource(R.drawable.intro_cutout),
            contentDescription = "A kitten cut out from its background",
            contentScale = ContentScale.Crop,
            alignment = PhotoFocus,
            modifier = Modifier.matchParentSize(),
        )
        // Before: the original photo, up to the handle.
        Image(
            painterResource(R.drawable.intro_photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = PhotoFocus,
            modifier = Modifier
                .matchParentSize()
                .drawWithContent { clipRect(right = size.width * reveal.value) { this@drawWithContent.drawContent() } },
        )

        // Handle.
        Box(
            Modifier
                .fillMaxHeight()
                .width(4.dp)
                .graphicsLayer { translationX = reveal.value * wPx - 2.dp.toPx() }
                .background(colors.surfaceContainerLowest),
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .size(52.dp)
                .graphicsLayer {
                    translationX = reveal.value * wPx - 26.dp.toPx()
                    scaleX = knobScale
                    scaleY = knobScale
                    rotationZ = (reveal.value - .5f) * 120f
                }
                .clip(knob)
                .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.SwapHoriz,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.graphicsLayer { rotationZ = -(reveal.value - .5f) * 120f },
            )
        }

        Tag("Before", Modifier.align(Alignment.TopStart).padding(14.dp))
        Tag("After", Modifier.align(Alignment.TopEnd).padding(14.dp))
    }
}

@Composable
private fun Tag(text: String, modifier: Modifier) {
    Surface(modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = .9f)) {
        Text(text, style = MaterialTheme.typography.labelLargeEmphasized, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

/** Keep the kitten's face in frame if the card crops the photo. */
private val PhotoFocus = BiasAlignment(0f, -.4f)

