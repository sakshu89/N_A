plugins {
    kotlin("jvm")
    application
}

group = "ai.antigem"
version = "1.0.0"

dependencies {
    implementation(kotlin("stdlib"))
    // Small, dependency-free JSON parser for talking to the local model server.
    implementation("org.json:json:20240303")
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
