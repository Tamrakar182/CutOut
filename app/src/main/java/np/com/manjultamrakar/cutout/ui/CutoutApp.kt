package np.com.manjultamrakar.cutout.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import np.com.manjultamrakar.cutout.editor.EditorEvent
import np.com.manjultamrakar.cutout.editor.EditorViewModel
import np.com.manjultamrakar.cutout.editor.ImageIO
import kotlinx.coroutines.launch

@Composable
fun CutoutApp(vm: EditorViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var confirmDiscard by remember { mutableStateOf(false) }
    var cameraTarget by rememberSaveable { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let(vm::open) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { taken ->
        if (taken) cameraTarget?.let(vm::open)
    }

    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                is EditorEvent.Message -> scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val result = snackbar.showSnackbar(
                        event.text,
                        actionLabel = if (event.offerShare) "Share" else null,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) vm.share()
                }
                is EditorEvent.Share -> {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType(event.mime)
                        .putExtra(Intent.EXTRA_STREAM, event.uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    send.clipData = android.content.ClipData.newRawUri(null, event.uri)
                    context.startActivity(Intent.createChooser(send, null))
                }
            }
        }
    }

    val editing = vm.ui.image != null
    BackHandler(enabled = editing) {
        if (vm.ui.dirty) confirmDiscard = true else vm.close()
    }

    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = editing,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = .92f)) togetherWith
                fadeOut(motion.fastEffectsSpec())
        },
        label = "screen",
    ) { inEditor ->
        if (inEditor) {
            EditorScreen(vm, snackbar, onClose = { if (vm.ui.dirty) confirmDiscard = true else vm.close() })
        } else {
            Box(Modifier.fillMaxSize()) {
                HomeScreen(
                    opening = vm.ui.opening,
                    onPick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                    onCamera = {
                        val target = ImageIO.cameraTarget(context)
                        cameraTarget = target
                        try {
                            camera.launch(target)
                        } catch (e: ActivityNotFoundException) {
                            scope.launch { snackbar.showSnackbar("No camera app available") }
                        }
                    },
                )
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 140.dp))
            }
        }
    }

    if (confirmDiscard) {
        DiscardDialog(
            onDiscard = {
                confirmDiscard = false
                vm.close()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}
