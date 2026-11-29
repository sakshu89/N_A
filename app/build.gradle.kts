plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ai.antigem.A_N"
    compileSdk = 33
    ndkVersion = "25.2.9519653"

    defaultConfig {
        applicationId = "ai.antigem.A_N"
        minSdk = 24
        targetSdk = 33
        versionCode = 5
        versionName = "1.0.5"

        ndk {
            // MediaPipe ships native libraries; keep the APK to the ABIs phones
            // and emulators actually use.
            abiFilters += listOf("arm64-v8a")
        }
    }

    // Shared Three.js holographic avatar asset (same source for desktop).
    sourceSets {
        getByName("main") {
            assets.srcDirs("$rootDir/avatar", "$rootDir/mobile-assets")
        }
    }

    externalNativeBuild {
        cmake {
            path("src/main/cpp/CMakeLists.txt")
        }
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.4.8"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    signingConfigs {
        getByName("debug") {
            // Checked-in debug key: every CI build has the SAME signature, so
            // in-app updates with `pm install -r` preserve all user data.
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    // libcactus.a is built against the shared libc++ runtime. AGP 7.4 does not
    // expose the CMake arguments DSL here, so copy the STL next to our JNI
    // library; without it System.loadLibrary("cactus_jni") fails at runtime.
    sourceSets.getByName("main").jniLibs.srcDir(
        layout.buildDirectory.dir("generated/stlJniLibs")
    )

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    packagingOptions {
        resources {
            excludes += "META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE*"
            excludes += "META-INF/NOTICE*"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
    implementation("androidx.activity:activity-compose:1.7.2")

    implementation("androidx.compose.ui:ui:1.4.0")
    implementation("androidx.compose.ui:ui-graphics:1.4.0")
    implementation("androidx.compose.foundation:foundation:1.4.0")
    implementation("androidx.compose.material:material:1.4.0")
    implementation("androidx.compose.material3:material3:1.1.0")

    // On-device LLM inference (LiteRT / MediaPipe). Real model execution.
    // NOTE: 0.10.28 ships Java-8 bytecode; 0.10.24/25/27 ship class file
    // version 65 which AGP 7.4.2's D8 cannot dex on the CI toolchain.
    implementation("com.google.mediapipe:tasks-genai:0.10.28")

    // Offline text recognition (OCR) for the Vision tab.
    implementation("com.google.mlkit:text-recognition:16.0.0")

    // Jarvis-style camera mode: MediaPipe hand tracking + CameraX.
    implementation("com.google.mediapipe:tasks-vision:0.10.28")
    val camerax = "1.2.3"
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")

    // Shizuku: user-granted ADB shell access for powerful Android control.
    implementation("dev.rikka.shizuku:api:12.2.0")
    implementation("dev.rikka.shizuku:provider:12.2.0")

    testImplementation("junit:junit:4.13.2")
}


val stlJniDir = layout.buildDirectory.dir("generated/stlJniLibs")

val copyLibCxxShared = tasks.register<Copy>("copyLibCxxShared") {
    val host = when {
        System.getProperty("os.name").toLowerCase().contains("win") -> "windows-x86_64"
        System.getProperty("os.name").toLowerCase().contains("mac") -> "darwin-x86_64"
        else -> "linux-x86_64"
    }
    from(
        File(
            android.ndkDirectory,
            "toolchains/llvm/prebuilt/$host/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so"
        )
    )
    into(stlJniDir.map { it.dir("arm64-v8a") })
}

tasks.named("preBuild").configure { dependsOn(copyLibCxxShared) }
