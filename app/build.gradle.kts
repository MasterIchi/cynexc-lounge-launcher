plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.cynexc.lounge"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.cynexc.lounge"
        minSdk = 26          // Android 8.0+ (Android TV / Google TV)
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// No third-party dependencies: the UI is a WebView loading assets/index.html,
// and everything else uses the Android platform APIs directly.
dependencies { }
