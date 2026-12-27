@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package np.com.manjultamrakar.cutout.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Brand palette, used where dynamic colour is unavailable (Android 10–11). */
private val BrandLight = lightColorScheme(
    primary = Color(0xFF6447D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6DEFF),
    onPrimaryContainer = Color(0xFF1E0060),
    secondary = Color(0xFF605B71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6DFF9),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF9B3C6C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8E7),
    onTertiaryContainer = Color(0xFF3E0024),
    background = Color(0xFFFCF8FF),
    onBackground = Color(0xFF1C1B20),
    surface = Color(0xFFFCF8FF),
    onSurface = Color(0xFF1C1B20),
    onSurfaceVariant = Color(0xFF48454E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F2FA),
    surfaceContainer = Color(0xFFF0ECF4),
    surfaceContainerHigh = Color(0xFFEBE6EF),
    surfaceContainerHighest = Color(0xFFE5E1E9),
    outline = Color(0xFF79757F),
    outlineVariant = Color(0xFFCAC4CF),
)

private val BrandDark = darkColorScheme(
    primary = Color(0xFFCBBEFF),
    onPrimary = Color(0xFF33139A),
    primaryContainer = Color(0xFF4B2EBD),
    onPrimaryContainer = Color(0xFFE6DEFF),
    secondary = Color(0xFFCAC3DC),
    onSecondary = Color(0xFF322E41),
    secondaryContainer = Color(0xFF494458),
    onSecondaryContainer = Color(0xFFE6DFF9),
    tertiary = Color(0xFFFFAFD1),
    onTertiary = Color(0xFF5E103C),
    tertiaryContainer = Color(0xFF7D2654),
    onTertiaryContainer = Color(0xFFFFD8E7),
    background = Color(0xFF131218),
    onBackground = Color(0xFFE5E1E9),
    surface = Color(0xFF131218),
    onSurface = Color(0xFFE5E1E9),
    onSurfaceVariant = Color(0xFFCAC4CF),
    surfaceContainerLowest = Color(0xFF0E0D13),
    surfaceContainerLow = Color(0xFF1C1B20),
    surfaceContainer = Color(0xFF201F25),
    surfaceContainerHigh = Color(0xFF2A292F),
    surfaceContainerHighest = Color(0xFF35343A),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF48454E),
)

@Composable
fun CutoutTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> BrandDark
        else -> BrandLight
    }
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        typography = CutoutTypography,
    ) {
        // A root surface so text and icons default to the right on-surface colour.
        Surface(color = MaterialTheme.colorScheme.surface, content = content)
    }
}
