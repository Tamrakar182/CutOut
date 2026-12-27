package np.com.manjultamrakar.cutout.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The familiar "transparent" pattern in the theme's surface tones, drawn with a repeating tile. */
@Composable
fun Checkerboard(
    modifier: Modifier = Modifier,
    cell: Dp = 10.dp,
    light: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    dark: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    val px = with(LocalDensity.current) { cell.roundToPx().coerceAtLeast(2) }
    val brush = remember(px, light, dark) {
        val tile = ImageBitmap(px * 2, px * 2)
        val canvas = Canvas(tile)
        val paint = Paint()
        paint.color = light
        canvas.drawRect(Rect(0f, 0f, px * 2f, px * 2f), paint)
        paint.color = dark
        canvas.drawRect(Rect(px.toFloat(), 0f, px * 2f, px.toFloat()), paint)
        canvas.drawRect(Rect(0f, px.toFloat(), px.toFloat(), px * 2f), paint)
        ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
    }
    Box(modifier.background(brush))
}
