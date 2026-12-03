import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Forked JVMs on Windows may fail to load classes from a path containing accents.
// Keep the source in its original location and place generated files in an ASCII path.
val windowsData = System.getenv("LOCALAPPDATA")
if (System.getProperty("os.name").startsWith("Windows") && !windowsData.isNullOrBlank() &&
    rootProject.projectDir.canonicalPath.any { it.code > 127 }) {
    val workspaceKey = MessageDigest.getInstance("SHA-256")
        .digest(rootProject.projectDir.canonicalPath.toByteArray(Charsets.UTF_8)).take(6)
        .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
    layout.buildDirectory.set(file("$windowsData/Android/builds/TroThongMinh-$workspaceKey/app"))
}

android {
    namespace = "vn.quan.trothongminh"
    compileSdk = 35
    defaultConfig {
        applicationId = "vn.quan.trothongminh"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
