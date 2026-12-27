@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalTextApi::class)

package np.com.manjultamrakar.cutout.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import np.com.manjultamrakar.cutout.R

/**
 * Google Sans Flex is a variable font. Every weight is an instance of the same file, so we
 * declare instances at fine steps; that lets text animate its weight smoothly.
 */
private fun flexFamily(round: Float, step: Int) = FontFamily(
    (100..1000 step step).map { w ->
        Font(
            R.font.google_sans_flex,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(w),
                FontVariation.Setting("ROND", round),
            ),
        )
    },
)

/** Default text: crisp, unrounded. */
val GoogleSansFlex = flexFamily(round = 0f, step = 50)

/** Emphasized and display text: fully rounded terminals, the Expressive voice. */
val GoogleSansFlexRounded = flexFamily(round = 100f, step = 25)

private fun TextStyle.flex(weight: Int, rounded: Boolean = false) =
    copy(fontFamily = if (rounded) GoogleSansFlexRounded else GoogleSansFlex, fontWeight = FontWeight(weight))

private val base = Typography()

val CutoutTypography = Typography(
    displayLarge = base.displayLarge.flex(400, rounded = true),
    displayMedium = base.displayMedium.flex(400, rounded = true),
    displaySmall = base.displaySmall.flex(400, rounded = true),
    headlineLarge = base.headlineLarge.flex(400),
    headlineMedium = base.headlineMedium.flex(400),
    headlineSmall = base.headlineSmall.flex(400),
    titleLarge = base.titleLarge.flex(500),
    titleMedium = base.titleMedium.flex(500),
    titleSmall = base.titleSmall.flex(500),
    bodyLarge = base.bodyLarge.flex(400),
    bodyMedium = base.bodyMedium.flex(400),
    bodySmall = base.bodySmall.flex(400),
    labelLarge = base.labelLarge.flex(500),
    labelMedium = base.labelMedium.flex(500),
    labelSmall = base.labelSmall.flex(500),
    displayLargeEmphasized = base.displayLargeEmphasized.flex(750, rounded = true),
    displayMediumEmphasized = base.displayMediumEmphasized.flex(750, rounded = true),
    displaySmallEmphasized = base.displaySmallEmphasized.flex(750, rounded = true),
    headlineLargeEmphasized = base.headlineLargeEmphasized.flex(700, rounded = true),
    headlineMediumEmphasized = base.headlineMediumEmphasized.flex(700, rounded = true),
    headlineSmallEmphasized = base.headlineSmallEmphasized.flex(700, rounded = true),
    titleLargeEmphasized = base.titleLargeEmphasized.flex(700, rounded = true),
    titleMediumEmphasized = base.titleMediumEmphasized.flex(700, rounded = true),
    titleSmallEmphasized = base.titleSmallEmphasized.flex(700, rounded = true),
    bodyLargeEmphasized = base.bodyLargeEmphasized.flex(600),
    bodyMediumEmphasized = base.bodyMediumEmphasized.flex(600),
    bodySmallEmphasized = base.bodySmallEmphasized.flex(600),
    labelLargeEmphasized = base.labelLargeEmphasized.flex(700, rounded = true),
    labelMediumEmphasized = base.labelMediumEmphasized.flex(700, rounded = true),
    labelSmallEmphasized = base.labelSmallEmphasized.flex(700, rounded = true),
)

/**
 * Text whose weight springs to [weight]. Starts at [from] when first shown, so headlines
 * "inflate" into place.
 */
@Composable
fun DynamicWeightText(
    text: String,
    style: TextStyle,
    weight: Int,
    modifier: Modifier = Modifier,
    from: Int = weight,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    var target by remember { mutableStateOf(from) }
    LaunchedEffect(weight) { target = weight }
    val animated by animateIntAsState(target, MaterialTheme.motionScheme.slowSpatialSpec(), label = "weight")
    Text(
        text,
        modifier = modifier,
        style = style.copy(fontWeight = FontWeight(animated.coerceIn(100, 1000))),
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
    )
}
