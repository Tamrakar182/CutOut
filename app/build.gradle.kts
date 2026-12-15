import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.cutout"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.cutout"
        minSdk = 29
        targetSdk = 36
        versionCode = 2
        versionName = "2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk { abiFilters += "arm64-v8a" }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }

    androidResources { noCompress += listOf("tflite", "task") }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.08.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    // Material 3 Expressive (floating toolbars, shape morphing, loading indicator, motion scheme).
    implementation("androidx.compose.material3:material3:1.5.0-alpha27")
    implementation("androidx.graphics:graphics-shapes:1.1.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // MediaPipe Tasks: Magic Touch v2 (InteractiveSegmenter) and EfficientDet-Lite2 (ObjectDetector).
    implementation("com.google.mediapipe:tasks-vision:1.4.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

// Model weights are not checked in; fetch any that are missing before building.
val modelDir = file("src/main/assets")
val models = mapOf(
    // EfficientDet-Lite2 FP16: the most accurate MediaPipe object detector.
    "detect.tflite" to "https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite2/float16/latest/efficientdet_lite2.tflite",
    // Magic Touch v2: INT8 encoder + decoder at 768 px (MediaPipe InteractiveSegmenter bundle).
    "segment.task" to "https://huggingface.co/litert-community/MediaPipe-InteractiveSegmenter-MagicTouch/resolve/main/interactive_segmentation.task",
)
val fetchModels = tasks.register("fetchModels") {
    outputs.files(models.keys.map { File(modelDir, it) })
    doLast {
        modelDir.mkdirs()
        models.forEach { (name, address) ->
            val target = File(modelDir, name)
            if (target.exists()) return@forEach
            logger.lifecycle("Fetching $name from $address")
            val tmp = File(temporaryDir, name)
            URI(address).toURL().openStream().use { input -> tmp.outputStream().use { input.copyTo(it) } }
            if (tmp.length() < 100_000) throw GradleException("Incomplete model $name")
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
tasks.named("preBuild") { dependsOn(fetchModels) }
