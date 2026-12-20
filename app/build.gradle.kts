plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
val ciVersionCode = providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toIntOrNull() ?: 3
android {
    namespace = "com.glowteddy.retroanimelauncher"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.glowteddy.retroanimelauncher"
        minSdk = 14
        targetSdk = 28
        versionCode = ciVersionCode.coerceAtLeast(3)
        versionName = "1.${ciVersionCode}"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
