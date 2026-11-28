plugins {
    kotlin("jvm")
    application
}

group = "ai.antigem"
version = "1.0.0"

// Shared Three.js holographic avatar asset.
sourceSets {
    main {
        resources.srcDirs("$rootDir/avatar")
    }
}

val javafxVersion = "17.0.10"
val osName = System.getProperty("os.name").toLowerCase()
val javafxPlatform = when {
    osName.contains("win") -> "win"
    osName.contains("mac") -> "mac"
    else -> "linux"
}

dependencies {
    implementation(kotlin("stdlib"))
    // Small, dependency-free JSON parser for talking to the local model server.
    implementation("org.json:json:20240303")
    // JavaFX WebView hosts the same Three.js avatar used on Android.
    listOf("base", "graphics", "controls", "media", "web", "swing").forEach { module ->
        implementation("org.openjfx:javafx-$module:$javafxVersion:$javafxPlatform")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

application {
    mainClass.set("ai.antigem.an.desktop.MainKt")
}

tasks.jar {
    archiveBaseName.set("desktop")
    archiveVersion.set("")
    manifest {
        attributes["Main-Class"] = "ai.antigem.an.desktop.MainKt"
    }
    duplicatesStrategy = org.gradle.api.file.DuplicatesStrategy.EXCLUDE
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/MANIFEST.MF")
    from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
}
