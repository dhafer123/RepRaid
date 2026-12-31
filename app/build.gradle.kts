plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.androidx.room3)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp) // Runs Hilt and Room, which write code while the app is built.
}

room3 {
    // How the tables look in each version. Git keeps them, because an update has to know what it starts from.
    schemaDirectory("$projectDir/schemas")
}

android {
    namespace = "com.dhafer.repraid"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.dhafer.repraid"
        minSdk = 28 // Android 9, the oldest version MediaPipe 1.5.0 supports
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Its own app on the phone. Otherwise it could only replace the signed one after uninstalling it,
            // and that deletes the saved fights.
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
            // The processors of real phones. Debug builds keep the emulator's too.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.DEBUG turns the workout recorder on.
    }
    androidResources {
        noCompress += "task" // The pose model is read straight from the APK.
    }
    packaging {
        // Compresses MediaPipe's native code and all Kotlin code. The APK is shared as a file, not through a store.
        jniLibs.useLegacyPackaging = true
        dex.useLegacyPackaging = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true // Robolectric needs the real texts and fonts.
            isReturnDefaultValues = true // Lets plain tests call Android's Log.
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.compose)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.room3.runtime)
    implementation(libs.hilt.android)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.mediapipe.tasks.vision) {
        // Sends usage reports to Google. Empty copies in com/google/android/datatransport replace it.
        exclude(group = "com.google.android.datatransport", module = "transport-runtime")
        exclude(group = "com.google.android.datatransport", module = "transport-backend-cct")
        // Downloads models and runs them on the graphics chip. Ours is in the app and uses the processor.
        exclude(group = "com.google.ai.edge.litert", module = "litert-api")
        exclude(group = "com.google.ai.edge.litert", module = "litert-gpu")
    }
    ksp(libs.androidx.room3.compiler)
    ksp(libs.hilt.compiler)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.hilt.android.testing)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    kspTest(libs.hilt.compiler)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
