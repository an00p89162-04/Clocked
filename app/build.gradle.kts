plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Google login / cloud save only switches on when google-services.json is present (see SETUP_LOGIN.md)
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.example.liveclockwalls"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.app.clocked"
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

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.1.2"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("com.google.android.gms:play-services-mlkit-subject-segmentation:16.0.0-beta1")
}
