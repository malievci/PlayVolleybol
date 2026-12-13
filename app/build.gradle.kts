plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Sürüm tek kaynaktan okunur: kök dizindeki VERSION dosyası
val appVersionName: String = file("../VERSION").readText().trim()
// CI'da her çalıştırmada artan build numarası (GitHub run number)
val appVersionCode: Int = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

android {
    namespace = "com.example.voleybol"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.voleybol"
        minSdk = 24
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersionName
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
