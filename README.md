# Cutout

Remove the background from any photo, on device. Built with Kotlin, Jetpack Compose and Material 3 Expressive.

## What it does

- **Auto subject.** EfficientDet-Lite2 (FP16) finds the main subject(s). Magic Touch segments each one, trying a few prompt points per box and keeping the mask that best fills it.
- **Tap to keep or erase.** Each tap runs Magic Touch v2 at that point. The photo is encoded once when it opens; each tap then only runs the small decoder against the cached features. The result is merged into the selection (max) or cut from it (min). Undo and redo keep 12 steps.
- **Brush.** Turn on the brush to paint by hand instead of tapping. Keep becomes a restore brush and Erase becomes an eraser. The brush stays a fixed size on screen, so zooming in gives finer control. Two fingers still pinch-zoom.
- **Sharper masks.** Magic Touch v2 sees a 768 px input. When the object covers less than a quarter of the frame, a second segmenter instance takes a close-up crop around it to recover detail, without disturbing the photo's cached encoding. The **Edges** toggle then runs a fast guided filter, so the soft upscaled mask snaps to the photo's real outlines.
- **Backgrounds.** Transparent, a blur of the original, white, black, or colours from the dynamic scheme. Transparent saves as PNG; other backgrounds save as JPEG to `Pictures/Cutout`. You can also share directly.
- **Ways in.** Photo picker, camera, or share/"Edit with" from another app.

Both models run through MediaPipe Tasks 1.4.0 on the CPU: Magic Touch v2 (INT8 encoder + decoder) via `InteractiveSegmenter`, which returns a float confidence mask for soft, natural edges, and EfficientDet-Lite2 via `ObjectDetector`. Photos are edited at up to 1920 px on the long side.

## Design

Material 3 Expressive (`material3` 1.5 alpha): `MaterialExpressiveTheme` with the expressive motion scheme, a floating toolbar with a FAB, shape-morphing buttons and swatches, `LoadingIndicator`, and `MaterialShapes`. Colours come from the wallpaper (dynamic colour) on Android 12+, falling back to a brand palette. The splash follows the dynamic palette too. Type is **Google Sans Flex** (variable, bundled in `res/font`), with rounded terminals for emphasized styles and animated weights. Its OFL licence is in `licenses/`. The intro photo is CC0 (credit in `licenses/IntroPhoto.txt`); its cutout was made with the app's own pipeline.

## Build

JDK 17+, Android SDK 37. `./gradlew assembleDebug`, or Run in Android Studio, on an ARM64 phone with Android 10+. The first build downloads the two models (`detect.tflite`, `segment.task`, about 43 MB together) into `app/src/main/assets`. If that is blocked, fetch the URLs listed in `app/build.gradle.kts` by hand.

Tests:
- `./gradlew testDebugUnitTest`: mask maths (resampling, IoU, box filter, guided filter).
- `./gradlew connectedDebugAndroidTest`: Magic Touch and auto subject on a device.

## Layout

```
app/src/main/java/app/cutout/
  MainActivity.kt        splash, edge-to-edge, incoming share/edit intents
  core/MaskOps.kt        pure mask maths (JVM-testable)
  ml/MagicTouch.kt       Magic Touch v2 via MediaPipe InteractiveSegmenter
  ml/SubjectDetector.kt  EfficientDet via MediaPipe
  ml/Segmenter.kt        tap → mask (two-pass), auto subject
  editor/Document.kt     mask, history, edge refinement, rendering
  editor/ImageIO.kt      decode, blur, save to gallery, share
  editor/EditorViewModel.kt
  ui/                    Compose screens, theme, type
```

Review upstream model licences before redistributing: [Magic Touch / Interactive Segmenter](https://ai.google.dev/edge/mediapipe/solutions/vision/interactive_segmenter), [EfficientDet-Lite2](https://ai.google.dev/edge/mediapipe/solutions/vision/object_detector).
