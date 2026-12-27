package np.com.manjultamrakar.cutout

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import np.com.manjultamrakar.cutout.editor.EditorViewModel
import np.com.manjultamrakar.cutout.ui.CutoutApp
import np.com.manjultamrakar.cutout.ui.theme.CutoutTheme

class MainActivity : ComponentActivity() {

    private val editor: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setOnExitAnimationListener { screen ->
            // The app is often ready before the cat finishes animating: let it play out first.
            val remaining = runCatching {
                screen.iconAnimationStartMillis + screen.iconAnimationDurationMillis - SystemClock.uptimeMillis()
            }.getOrDefault(0L).coerceIn(0L, 1_500L)
            val icon: View? = runCatching { screen.iconView }.getOrNull()
            icon?.animate()?.scaleX(1.15f)?.scaleY(1.15f)?.alpha(0f)?.setStartDelay(remaining + 220)?.setDuration(260)?.start()
            screen.view.animate()
                .alpha(0f)
                .setStartDelay(remaining + 280)
                .setDuration(260)
                .withEndAction { screen.remove() }
                .start()
        }
        enableEdgeToEdge()
        setContent { CutoutTheme { CutoutApp(editor) } }
        if (savedInstanceState == null) handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Opens photos shared to us or sent with "Open with" / "Edit with". */
    private fun handle(intent: Intent?) {
        val uri: Uri? = when (intent?.action) {
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            Intent.ACTION_VIEW, Intent.ACTION_EDIT -> intent.data
            else -> null
        }
        uri?.let(editor::open)
    }
}
