plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.claudechat"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.claudechat"
        minSdk = 24            // Android 7.0
        targetSdk = 34
        versionCode = 2
        versionName = "1.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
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

dependencies {
    // Only RecyclerView: efficient chat list (views are reused, not all created at once).
    implementation("androidx.recyclerview:recyclerview:1.3.2")
}
