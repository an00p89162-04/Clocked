plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.liveclockwalls"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.example.liveclockwalls"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    signingConfigs {
        // Fixed key committed to the repo so every build is signed the same
        // and new APKs update the installed app instead of conflicting.
        create("fixed") {
            storeFile = file("clocked-debug.keystore")
            storePassword = "android"
            keyAlias = "clocked"
            keyPassword = "android"
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("fixed") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
