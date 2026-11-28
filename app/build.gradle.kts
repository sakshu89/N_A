plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ai.linux.assistant"
    compileSdk = 34
    defaultConfig {
        applicationId = "ai.linux.assistant"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
    implementation("androidx.activity:activity-ktx:1.7.2")
    implementation("androidx.compose.ui:ui:1.5.0")
    implementation("androidx.compose.ui:ui-graphics:1.5.0")
    implementation("androidx.compose.ui:ui-unit:1.5.0")
    implementation("androidx.compose.ui:ui-framework:1.5.0")
    implementation("androidx.material3:material3:1.2.0")
    testImplementation(junit:junit:4.13.2)
    androidTestImplementation("androidx.compose.ui:ui-test-compose:1.5.0")
    androidTestImplementation("androidx.espresso:espresso-core:3.5.0")
}