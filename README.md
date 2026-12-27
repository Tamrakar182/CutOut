<p align="center">
  <img src="docs/banner.png" alt="Cutout: remove the background from any photo, on device" width="100%">
</p>

<p align="center">
  <a href="https://github.com/Tamrakar182/CutOut/actions/workflows/release.yml"><img src="https://github.com/Tamrakar182/CutOut/actions/workflows/release.yml/badge.svg?branch=main" alt="Build"></a>
  <a href="https://github.com/Tamrakar182/CutOut/releases/latest"><img src="https://img.shields.io/github/v/release/Tamrakar182/CutOut?sort=semver&label=release&color=005bbf" alt="Latest release"></a>
  <a href="https://github.com/Tamrakar182/CutOut/releases"><img src="https://img.shields.io/github/downloads/Tamrakar182/CutOut/total?color=005bbf" alt="Downloads"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white" alt="Android 10+">
  <img src="https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose, Material 3 Expressive">
  <img src="https://img.shields.io/badge/MediaPipe-1.4-0097A7?logo=google&logoColor=white" alt="MediaPipe">
  <img src="https://img.shields.io/badge/runs-100%25%20on%20device-FFDB39" alt="Runs on device">
</p>

<p align="center">
  <a href="https://github.com/Tamrakar182/CutOut/releases/latest"><img src="https://img.shields.io/badge/Download%20APK-latest-005bbf?style=for-the-badge&logo=android&logoColor=white" alt="Download the latest APK"></a>
</p>

<p align="center">
  <img src="docs/screenshots/intro.png" width="30%" alt="Intro screen with a before and after kitten">
  &nbsp;
  <img src="docs/screenshots/editor.png" width="30%" alt="Editor with a parrot cut out automatically">
  &nbsp;
  <img src="docs/screenshots/splash.png" width="30%" alt="Splash screen with the cat icon">
</p>

**Cutout** removes the background from any photo, right on your phone. Open a photo and the subject
is found for you. Tap to keep or erase anything else, paint fine details with the brush, then save a
transparent PNG or share it. No account, and your photos are never uploaded.

## Features

| Feature                         | What it does                                                                                                                                                                                    |
|---------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| ✨ **Auto subject**             | EfficientDet-Lite2 finds the main subject(s). Magic Touch v2 segments each one, trying a few prompt points per box and keeping the mask that best fills it.                                     |
| 👆 **Tap to keep or erase**     | Each tap runs Magic Touch v2 at that point and merges the result into the selection or cuts it out. The photo is encoded once; each tap only runs the small decoder. 12 steps of undo and redo. |
| 🖌️ **Restore brush and eraser** | Paint by hand when a tap isn't precise enough. The brush stays the same size on screen, so zooming in gives finer control. Two fingers still pinch-zoom.                                        |
| 🔍 **Sharp edges**              | Small subjects get a second close-up pass. The **Edges** toggle runs a fast guided filter so the mask snaps to the photo's real outlines, even fur.                                             |
| 🎨 **Backgrounds**              | Transparent, a blur of the original, white, black, or colours from your wallpaper palette. Transparent saves as PNG, the rest as JPEG to `Pictures/Cutout`.                                     |
| 📥 **Ways in**                  | Photo picker, camera, or *Share* / *Edit with* from any other app.                                                                                                                              |

## Install

Grab `Cutout-<version>.apk` from
the [latest release](https://github.com/Tamrakar182/CutOut/releases/latest) and open it on your
phone. You need Android 10 or newer on a 64-bit ARM phone. Every push to `main` publishes a new
release automatically.

## How it works

Both models run through MediaPipe Tasks 1.4 on the CPU:

- **Magic Touch v2** (`InteractiveSegmenter`): an INT8 encoder and decoder at 768 × 768. It returns
  a float confidence mask, which gives soft, natural edges.
- **EfficientDet-Lite2 FP16** (`ObjectDetector`): finds subjects for the auto button.

Photos are edited at up to 1920 px on the long side. The models are downloaded by Gradle on the
first build and are not stored in the repo.

Cutout has no networking code of its own. MediaPipe adds the internet permission and includes
Google's library for sending usage statistics.

## Design

Material 3 Expressive (`material3` 1.5):

- `MaterialExpressiveTheme` with the expressive motion scheme.
- A floating toolbar, shape-morphing buttons and swatches, `LoadingIndicator` and `MaterialShapes`.
- Colours follow your wallpaper (dynamic colour) on Android 12+, including the app icon background
  and the animated splash screen.
- Type is **Google Sans Flex**, a variable font with rounded terminals for emphasized styles and
  animated weights.

## Build

You need JDK 17+ and Android SDK 37.1.

```bash
./gradlew assembleDebug            # debug APK
./gradlew testDebugUnitTest        # mask maths: resampling, IoU, box and guided filters
./gradlew connectedDebugAndroidTest  # Magic Touch and auto subject on a device
```

The first build downloads `detect.tflite` and `segment.task` (about 43 MB) into
`app/src/main/assets`. If that is blocked, fetch the URLs listed in `app/build.gradle.kts` by hand.

Release builds read their signing key from `CUTOUT_KEYSTORE`, `CUTOUT_KEYSTORE_PASSWORD`,
`CUTOUT_KEY_ALIAS` and `CUTOUT_KEY_PASSWORD`. Without those they fall back to the debug key. CI
takes the key from the `CUTOUT_KEYSTORE_BASE64` secret.

<details>
<summary>Project layout</summary>

```
app/src/main/java/np/com/manjultamrakar/cutout/
  MainActivity.kt        splash, edge-to-edge, incoming share/edit intents
  core/MaskOps.kt        pure mask maths (JVM-testable)
  ml/MagicTouch.kt       Magic Touch v2 via MediaPipe InteractiveSegmenter
  ml/SubjectDetector.kt  EfficientDet-Lite2 via MediaPipe
  ml/Segmenter.kt        tap → mask (two-pass), auto subject
  editor/Document.kt     mask, history, brush, edge refinement, rendering
  editor/ImageIO.kt      decode, blur, save to gallery, share
  editor/EditorViewModel.kt
  ui/                    Compose screens, theme, type
```

</details>

What is missing is in the [roadmap](docs/ROADMAP.md).

## Credits

- [MediaPipe](https://ai.google.dev/edge/mediapipe) Magic Touch
  and [EfficientDet-Lite2](https://ai.google.dev/edge/mediapipe/solutions/vision/object_detector) by
  Google. Review their licences before redistributing.
- [Google Sans Flex](https://fonts.google.com/specimen/Google+Sans+Flex), SIL Open Font License
  (`licenses/GoogleSansFlex-OFL.txt`).
- Intro photo: *A focused kitten* by Ty Swartz, CC0 (`licenses/IntroPhoto.txt`). Its cutout was made
  with Cutout's own pipeline.
