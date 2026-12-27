import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "np.com.manjultamrakar.cutout"
    compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = libs.versions.compileSdkMinor.get().toInt() } }

    defaultConfig {
        applicationId = "np.com.manjultamrakar.cutout"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        // CI passes the run number in, so every build on main gets a newer version.
        versionCode = providers.environmentVariable("CUTOUT_VERSION_CODE").orNull?.toInt() ?: providers.gradleProperty("versionCode").get().toInt()
        versionName = providers.environmentVariable("CUTOUT_VERSION_NAME").orNull ?: providers.gradleProperty("versionName").get()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk { abiFilters += "arm64-v8a" }
    }

    // Release signing comes from the environment (CI secrets, or a local keystore). Without it,
    // release builds fall back to the debug key so they still install.
    val keystore = providers.environmentVariable("CUTOUT_KEYSTORE").orNull?.let(::file)?.takeIf { it.exists() }
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = keystore
                storePassword = providers.environmentVariable("CUTOUT_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("CUTOUT_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("CUTOUT_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.java.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.java.get())
    }

    buildFeatures { compose = true }

    androidResources { noCompress += listOf("tflite", "task") }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.bundles.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.mediapipe.tasks.vision)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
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
    description = "Fetch Models during Build phase"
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
