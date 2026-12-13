plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.carinfo"
    compileSdk { version = release(37) }

    defaultConfig {
        applicationId = "com.example.carinfo"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
}
